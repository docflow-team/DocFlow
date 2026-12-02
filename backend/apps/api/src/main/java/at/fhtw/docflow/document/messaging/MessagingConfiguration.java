package at.fhtw.docflow.document.messaging;

import at.fhtw.docflow.messaging.DocumentUploadedMessage;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.amqp.core.Queue;

@Configuration
public class MessagingConfiguration {

    @Bean
    public Queue ocrQueue() {
        return new Queue(DocumentUploadedMessage.QUEUE, true);
    };

    @Bean
    public MessageConverter ocrMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
