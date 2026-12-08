package com.intellidispatch.delivery;

import com.intellidispatch.model.NotificationResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Stage 12a Receiver: Server-Sent Events (SSE) broadcaster streaming processed notifications
 * in exact processing completion order to live dashboard subscribers.
 */
@Service
public class SseReceiverService {

    private static final Logger log = LoggerFactory.getLogger(SseReceiverService.class);

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(ex -> emitters.remove(emitter));

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data(Map.of("status", "connected", "subscribers", emitters.size())));
        } catch (IOException ex) {
            emitters.remove(emitter);
        }
        return emitter;
    }

    public void publishProcessed(NotificationResponse notification) {
        broadcast("notification", notification);
    }

    public void publishIngested(NotificationResponse notification) {
        broadcast("ingested", notification);
    }

    private void broadcast(String eventName, NotificationResponse notification) {
        if (emitters.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name(eventName)
                        .id(String.valueOf(notification.id()))
                        .data(notification));
            } catch (Exception ex) {
                emitters.remove(emitter);
                log.debug("Removed disconnected SSE subscriber");
            }
        }
    }

    public int subscriberCount() {
        return emitters.size();
    }
}
