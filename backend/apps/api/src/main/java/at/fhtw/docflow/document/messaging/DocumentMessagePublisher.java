package at.fhtw.docflow.document.messaging;

import at.fhtw.docflow.document.application.DocumentMessageService;
import at.fhtw.docflow.messaging.DocumentUploadedMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class DocumentMessagePublisher implements DocumentMessageService {

    private static final Logger logger = LoggerFactory.getLogger(DocumentMessagePublisher.class);
    private final RabbitTemplate rabbitTemplate;

    public DocumentMessagePublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publishMessage(Long documentId, String objectKey) {

        UUID requestId = UUID.randomUUID();

        DocumentUploadedMessage message = new DocumentUploadedMessage(documentId, requestId, objectKey, requestId.toString());

        try {
            rabbitTemplate.convertAndSend(DocumentUploadedMessage.QUEUE, message);
            logger.info("Published DocumentUploaded for " + documentId + " to queue " + DocumentUploadedMessage.QUEUE + " (request " + requestId + ")");
          } catch (AmqpException exception) {
              throw new PublishException("Failed to publish DocumentUploaded for document " + documentId, exception);
          }
    }
}
