package at.fhtw.docflow.document.application;

import at.fhtw.docflow.document.domain.Document;
import at.fhtw.docflow.document.domain.Document.InvalidDocumentException;
import at.fhtw.docflow.document.domain.Document.InvalidDocumentException.Reason;
import at.fhtw.docflow.document.application.DocumentStorage.StorageException;
import at.fhtw.docflow.identity.application.CurrentUser;
import org.apache.pdfbox.Loader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Set;
import java.util.List;
import java.util.HashSet;

@Profile("!bootstrap-admin")
@Service
public class DefaultDocumentService implements DocumentService {
    private static final Logger log = LoggerFactory.getLogger(DefaultDocumentService.class);
    private final DocumentRepository documents;
    private final CategoryRepository categories;
    private final DocumentStorage storage;
    private final CurrentUser currentUser;
    private final TransactionTemplate transactions;
    private final DocumentMessageService messages;

    public DefaultDocumentService(DocumentRepository documents, CategoryRepository categories,
                                  DocumentStorage storage, CurrentUser currentUser,
                                  PlatformTransactionManager transactionManager, DocumentMessageService documentMessageService) {
        this.documents = documents;
        this.categories = categories;
        this.storage = storage;
        this.currentUser = currentUser;
        this.transactions = new TransactionTemplate(transactionManager);
        this.messages = documentMessageService;
    }

    public Document upload(Document.Metadata metadata, String filename, String contentType, byte[] content) {
        String originalFilename = Document.normalizeFilename(filename);
        validatePdf(content, contentType);
        Long owner = currentUser.id();
        String key = storage.store(new ByteArrayInputStream(content), content.length);
        Document document;
        
        try {
            // Include the actual commit in this boundary so commit failures also clean up the object.
            document = transactions.execute(status -> documents.save(new Document(null, owner, metadata,
                    originalFilename, key, content.length, null, null, Set.of(), Set.of())));
        } catch (RuntimeException exception) {
            removeObject(null, key);
            throw exception;
        }

        log.info("Document {} has been uploaded by owner {}", document.getId(), owner);

        try {
            messages.publishMessage(document.getId(), document.getObjectKey());
        } catch (DocumentMessageService.PublishException exception) {
            log.error("Document {} is stored, but OCR processing was not requested", document.getId(), exception); // write the message
        }

        return document;
    }

    @Transactional(readOnly = true)
    public DocumentPage getAllDocuments(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidDocumentException("Page must be non-negative and size must be between 1 and 100");
        }
        return documents.findAllByOwnerId(currentUser.id(), page, size);
    }

    @Transactional(readOnly = true)
    public Document getDocumentById(Long id) {
        return documents.findByIdAndOwnerId(id, currentUser.id()).orElseThrow();
    }

    @Transactional
    public Document updateMetadata(Long id, Document.Metadata metadata) {
        Document document = getDocumentById(id);
        document.updateMetadata(metadata);
        return documents.save(document);
    }

    @Transactional(readOnly = true)
    public Download download(Long id) {
        Document document = getDocumentById(id);
        try (var content = storage.read(document.getObjectKey())) {
            return new Download(document.getOriginalFilename(), content.readAllBytes());
        } catch (IOException exception) {
            throw new StorageException(exception);
        }
    }

    public void deleteDocument(Long id) {
        Document document = transactions.execute(status -> documents
                .deleteByIdAndOwnerId(id, currentUser.id()).orElseThrow());
        removeObject(document.getId(), document.getObjectKey());
    }

    @Transactional
    public Document replaceCategories(Long documentId, List<Long> categoryIds) {
        Document document = getDocumentById(documentId);
        if (categoryIds == null || categoryIds.stream().anyMatch(id -> id == null || id <= 0)
                || new HashSet<>(categoryIds).size() != categoryIds.size()) {
            throw new InvalidDocumentException("Category IDs must be positive and unique");
        }
        var selected = categories.findAllById(categoryIds);
        if (selected.size() != categoryIds.size()) {
            throw new InvalidDocumentException("Unknown category ID");
        }
        document.replaceCategories(selected);
        return documents.save(document);
    }

    @Transactional
    public Document replaceTags(Long documentId, List<String> tags) {
        Document document = getDocumentById(documentId);
        document.replaceTags(tags);
        return documents.save(document);
    }

    private void removeObject(Long documentId, String key) {
        try {
            storage.delete(key);
        } catch (StorageException exception) {
            log.warn("Object cleanup failed for document {} and key {}; manual cleanup is required", documentId, key);
        }
    }

    private static void validatePdf(byte[] content, String contentType) {
        if (content == null || content.length == 0) throw new InvalidDocumentException("PDF must not be empty");
        if (content.length > Document.MAX_PDF_BYTES) {
            throw new InvalidDocumentException(Reason.TOO_LARGE, "PDF must not exceed 10 MiB");
        }
        if (!"application/pdf".equalsIgnoreCase(contentType)) {
            throw new InvalidDocumentException(Reason.UNSUPPORTED_TYPE, "Only application/pdf files are supported");
        }
        try (var pdf = Loader.loadPDF(content)) {
            if (pdf.isEncrypted()) throw new InvalidDocumentException("Encrypted PDFs are not supported");
            if (pdf.getNumberOfPages() < 1 || pdf.getNumberOfPages() > 50) {
                throw new InvalidDocumentException("PDF must contain 1-50 pages");
            }
        } catch (IOException exception) {
            throw new InvalidDocumentException("File must be a parseable, unencrypted PDF");
        }
    }
}
