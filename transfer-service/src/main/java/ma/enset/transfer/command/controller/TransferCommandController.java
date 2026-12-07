package ma.enset.transfer.command.controller;

import ma.enset.transfer.common.commands.CancelTransferCommand;
import ma.enset.transfer.common.commands.CreateTransferCommand;
import ma.enset.transfer.common.commands.ExecuteTransferCommand;
import ma.enset.transfer.common.commands.RejectTransferCommand;
import ma.enset.transfer.common.enums.TransferType;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/commands/transfers")
public class TransferCommandController {

    private final CommandGateway commandGateway;
    private final EventStore eventStore;

    public TransferCommandController(CommandGateway commandGateway, EventStore eventStore) {
        this.commandGateway = commandGateway;
        this.eventStore = eventStore;
    }

    public record TransferRequest(String beneficiaryId, String sourceRib, BigDecimal amount,
                                  String description, TransferType type) {
    }

    @PostMapping
    public CompletableFuture<String> create(@RequestBody TransferRequest r) {
        return commandGateway.send(new CreateTransferCommand(
                UUID.randomUUID().toString(), r.beneficiaryId(), r.sourceRib(), r.amount(),
                r.description(), LocalDateTime.now(), r.type()));
    }

    @PutMapping("/{id}/execute")
    public CompletableFuture<Object> execute(@PathVariable String id) {
        return commandGateway.send(new ExecuteTransferCommand(id));
    }

    @PutMapping("/{id}/reject")
    public CompletableFuture<Object> reject(@PathVariable String id, @RequestParam(required = false) String reason) {
        return commandGateway.send(new RejectTransferCommand(id, reason));
    }

    @PutMapping("/{id}/cancel")
    public CompletableFuture<Object> cancel(@PathVariable String id) {
        return commandGateway.send(new CancelTransferCommand(id));
    }

    /** Consultation de l'Event Store : historique d'un virement. */
    @GetMapping("/{id}/events")
    public List<Map<String, Object>> events(@PathVariable String id) {
        return eventStore.readEvents(id).asStream().map(e -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("sequence", e.getSequenceNumber());
            m.put("type", e.getPayloadType().getSimpleName());
            m.put("timestamp", e.getTimestamp().toString());
            m.put("payload", e.getPayload());
            return m;
        }).toList();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleException(Exception e) {
        Throwable cause = e;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return ResponseEntity.badRequest().body(Map.of("error", String.valueOf(cause.getMessage())));
    }
}
