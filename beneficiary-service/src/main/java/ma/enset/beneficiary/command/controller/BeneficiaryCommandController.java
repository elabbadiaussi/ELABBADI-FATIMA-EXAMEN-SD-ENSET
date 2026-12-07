package ma.enset.beneficiary.command.controller;

import ma.enset.beneficiary.common.commands.CreateBeneficiaryCommand;
import ma.enset.beneficiary.common.commands.DeleteBeneficiaryCommand;
import ma.enset.beneficiary.common.commands.UpdateBeneficiaryCommand;
import ma.enset.beneficiary.common.enums.PersonType;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/commands/beneficiaries")
public class BeneficiaryCommandController {

    private final CommandGateway commandGateway;
    private final EventStore eventStore;

    public BeneficiaryCommandController(CommandGateway commandGateway, EventStore eventStore) {
        this.commandGateway = commandGateway;
        this.eventStore = eventStore;
    }

    public record BeneficiaryRequest(String nom, String prenom, String rib, PersonType type) {
    }

    @PostMapping
    public CompletableFuture<String> create(@RequestBody BeneficiaryRequest request) {
        return commandGateway.send(new CreateBeneficiaryCommand(
                UUID.randomUUID().toString(),
                request.nom(), request.prenom(), request.rib(), request.type()));
    }

    @PutMapping("/{id}")
    public CompletableFuture<Object> update(@PathVariable String id, @RequestBody BeneficiaryRequest request) {
        return commandGateway.send(new UpdateBeneficiaryCommand(
                id, request.nom(), request.prenom(), request.rib(), request.type()));
    }

    @DeleteMapping("/{id}")
    public CompletableFuture<Object> delete(@PathVariable String id) {
        return commandGateway.send(new DeleteBeneficiaryCommand(id));
    }

    /** Consultation de l'Event Store : historique des evenements d'un beneficiaire. */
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
        return ResponseEntity.badRequest().body(Map.of("error", cause.getMessage()));
    }
}
