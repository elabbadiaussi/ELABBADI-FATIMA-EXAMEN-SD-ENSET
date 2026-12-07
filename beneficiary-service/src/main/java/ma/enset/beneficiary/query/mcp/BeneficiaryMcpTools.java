package ma.enset.beneficiary.query.mcp;

import ma.enset.beneficiary.common.queries.GetAllBeneficiariesQuery;
import ma.enset.beneficiary.common.queries.GetBeneficiaryByIdQuery;
import ma.enset.beneficiary.query.entity.Beneficiary;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Outils MCP exposes par la partie LECTURE (Query) du service des beneficiaires.
 * Ils passent par le QueryGateway d'Axon (CQRS) : aucun acces en ecriture.
 */
@Component
public class BeneficiaryMcpTools {

    private final QueryGateway queryGateway;

    public BeneficiaryMcpTools(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @Tool(description = "Liste les beneficiaires de la banque. Peut filtrer par mot-cle sur le nom ou le prenom.")
    public List<Beneficiary> listBeneficiaries(
            @ToolParam(description = "Mot-cle optionnel (nom ou prenom). Vide pour tous.", required = false) String keyword) {
        return List.of(queryGateway.query(new GetAllBeneficiariesQuery(keyword),
                ResponseTypes.instanceOf(Beneficiary[].class)).join());
    }

    @Tool(description = "Retourne le detail d'un beneficiaire (nom, prenom, RIB, type de personne) a partir de son identifiant.")
    public Beneficiary getBeneficiaryById(@ToolParam(description = "Identifiant du beneficiaire") String id) {
        return queryGateway.query(new GetBeneficiaryByIdQuery(id), ResponseTypes.instanceOf(Beneficiary.class)).join();
    }
}
