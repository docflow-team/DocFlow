package at.fhtw.docflow.ocr;

import at.fhtw.docflow.messaging.DocumentUploadedMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class OcrListener {

    private static final Logger log = LoggerFactory.getLogger(OcrListener.class);

    @RabbitListener(queues = DocumentUploadedMessage.QUEUE)
    public void onUploaded(DocumentUploadedMessage message) {

        log.info("OCR received document {} (object {})",  message.documentId(), message.objectKey());
    }
}
