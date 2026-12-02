package at.fhtw.docflow.messaging;

import java.util.UUID;

public record DocumentUploadedMessage(Long documentId, UUID requestId, String objectKey, String correlationId)
{
    public static final String TYPE = "DocumentUploaded.v1";
    public static final String QUEUE = "Docflow.ocr";
}
