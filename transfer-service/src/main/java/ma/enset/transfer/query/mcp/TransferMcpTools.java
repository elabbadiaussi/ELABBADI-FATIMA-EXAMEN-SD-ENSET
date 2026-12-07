package ma.enset.transfer.query.mcp;

import ma.enset.transfer.common.enums.TransferStatus;
import ma.enset.transfer.common.queries.GetAllTransfersQuery;
import ma.enset.transfer.common.queries.GetTransferByIdQuery;
import ma.enset.transfer.common.queries.GetTransfersByBeneficiaryQuery;
import ma.enset.transfer.query.entity.Transfer;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Outils MCP exposes par la partie LECTURE (Query) du service des virements.
 */
@Component
public class TransferMcpTools {

    private final QueryGateway queryGateway;

    public TransferMcpTools(QueryGateway queryGateway) {
        this.queryGateway = queryGateway;
    }

    @Tool(description = "Liste les virements. Filtre optionnel par etat : PENDING, EXECUTED, REJECTED ou CANCELED.")
    public List<Transfer> listTransfers(
            @ToolParam(description = "Etat optionnel : PENDING, EXECUTED, REJECTED, CANCELED. Vide pour tous.", required = false) String status) {
        TransferStatus st = (status == null || status.isBlank()) ? null : TransferStatus.valueOf(status.trim().toUpperCase());
        return List.of(queryGateway.query(new GetAllTransfersQuery(st), ResponseTypes.instanceOf(Transfer[].class)).join());
    }

    @Tool(description = "Retourne le detail d'un virement (montant, date, type, etat...) a partir de son identifiant.")
    public Transfer getTransferById(@ToolParam(description = "Identifiant du virement") String id) {
        return queryGateway.query(new GetTransferByIdQuery(id), ResponseTypes.instanceOf(Transfer.class)).join();
    }

    @Tool(description = "Liste tous les virements envoyes a un beneficiaire donne.")
    public List<Transfer> listTransfersByBeneficiary(@ToolParam(description = "Identifiant du beneficiaire") String beneficiaryId) {
        return List.of(queryGateway.query(new GetTransfersByBeneficiaryQuery(beneficiaryId),
                ResponseTypes.instanceOf(Transfer[].class)).join());
    }
}
