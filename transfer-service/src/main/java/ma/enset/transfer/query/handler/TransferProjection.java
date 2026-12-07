package ma.enset.transfer.query.handler;

import ma.enset.transfer.common.events.TransferCreatedEvent;
import ma.enset.transfer.common.events.TransferStatusChangedEvent;
import ma.enset.transfer.common.queries.GetAllTransfersQuery;
import ma.enset.transfer.common.queries.GetTransferByIdQuery;
import ma.enset.transfer.common.queries.GetTransfersByBeneficiaryQuery;
import ma.enset.transfer.query.entity.Transfer;
import ma.enset.transfer.query.repository.TransferRepository;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Transactional
public class TransferProjection {

    private final TransferRepository repository;

    public TransferProjection(TransferRepository repository) {
        this.repository = repository;
    }

    // ===================== Event Handlers =====================

    @EventHandler
    public void on(TransferCreatedEvent e) {
        Transfer t = new Transfer();
        t.setId(e.id());
        t.setBeneficiaryId(e.beneficiaryId());
        t.setSourceRib(e.sourceRib());
        t.setAmount(e.amount());
        t.setDescription(e.description());
        t.setDate(e.date());
        t.setType(e.type());
        t.setStatus(e.status());
        repository.save(t);
    }

    @EventHandler
    public void on(TransferStatusChangedEvent e) {
        repository.findById(e.id()).ifPresent(t -> {
            t.setStatus(e.newStatus());
            t.setLastStatusReason(e.reason());
            repository.save(t);
        });
    }

    // ===================== Query Handlers (tableaux : compatibles serializer Jackson) =====================

    @QueryHandler
    public Transfer[] handle(GetAllTransfersQuery q) {
        List<Transfer> list = q.status() == null ? repository.findAll() : repository.findByStatus(q.status());
        return list.toArray(new Transfer[0]);
    }

    @QueryHandler
    public Transfer handle(GetTransferByIdQuery q) {
        return repository.findById(q.id())
                .orElseThrow(() -> new IllegalArgumentException("Virement introuvable : " + q.id()));
    }

    @QueryHandler
    public Transfer[] handle(GetTransfersByBeneficiaryQuery q) {
        return repository.findByBeneficiaryId(q.beneficiaryId()).toArray(new Transfer[0]);
    }
}
