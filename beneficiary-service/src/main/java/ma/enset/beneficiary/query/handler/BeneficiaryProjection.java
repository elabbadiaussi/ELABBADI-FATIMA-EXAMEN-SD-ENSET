package ma.enset.beneficiary.query.handler;

import ma.enset.beneficiary.common.events.BeneficiaryCreatedEvent;
import ma.enset.beneficiary.common.events.BeneficiaryDeletedEvent;
import ma.enset.beneficiary.common.events.BeneficiaryUpdatedEvent;
import ma.enset.beneficiary.common.queries.GetAllBeneficiariesQuery;
import ma.enset.beneficiary.common.queries.GetBeneficiaryByIdQuery;
import ma.enset.beneficiary.query.entity.Beneficiary;
import ma.enset.beneficiary.query.repository.BeneficiaryRepository;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Transactional
public class BeneficiaryProjection {

    private final BeneficiaryRepository repository;

    public BeneficiaryProjection(BeneficiaryRepository repository) {
        this.repository = repository;
    }

    // ===================== Event Handlers : mise a jour du read model =====================

    @EventHandler
    public void on(BeneficiaryCreatedEvent e) {
        repository.save(new Beneficiary(e.id(), e.nom(), e.prenom(), e.rib(), e.type()));
    }

    @EventHandler
    public void on(BeneficiaryUpdatedEvent e) {
        repository.save(new Beneficiary(e.id(), e.nom(), e.prenom(), e.rib(), e.type()));
    }

    @EventHandler
    public void on(BeneficiaryDeletedEvent e) {
        repository.deleteById(e.id());
    }

    // ===================== Query Handlers =====================

    /**
     * Retourne un tableau (et non une List) : avec le serializer Jackson d'Axon,
     * le type generique d'une List est perdu lors du transit par Axon Server.
     */
    @QueryHandler
    public Beneficiary[] handle(GetAllBeneficiariesQuery query) {
        String kw = query.keyword();
        List<Beneficiary> result = (kw == null || kw.isBlank())
                ? repository.findAll()
                : repository.findByNomContainingIgnoreCaseOrPrenomContainingIgnoreCase(kw, kw);
        return result.toArray(new Beneficiary[0]);
    }

    @QueryHandler
    public Beneficiary handle(GetBeneficiaryByIdQuery query) {
        return repository.findById(query.id())
                .orElseThrow(() -> new IllegalArgumentException("Beneficiaire introuvable : " + query.id()));
    }
}
