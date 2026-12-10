package br.com.mdautoeletrica.infrastructure.sqlite;

import br.com.mdautoeletrica.application.BaseConhecimentoRepository;
import br.com.mdautoeletrica.domain.DocumentoConhecimento;
import java.util.List;
import java.util.Objects;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Popula a base de conhecimento da MD Auto Elétrica na inicialização, apenas
 * quando ela está vazia. Como a verificação é feita pela contagem de
 * documentos, a operação é idempotente entre reinícios da aplicação.
 *
 * <p>Executa antes dos demais runners (como o chat do CLI) para que o
 * atendimento já encontre o conhecimento disponível.</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BaseConhecimentoSeeder implements ApplicationRunner {

    static final List<DocumentoConhecimento> DOCUMENTOS_INICIAIS = List.of(
            DocumentoConhecimento.novo(
                    "Bateria: teste, carga e troca",
                    "Serviços",
                    "Testamos e trocamos baterias de carros e utilitários. Fazemos teste de carga e "
                            + "do sistema de carga para identificar se a bateria descarrega por falha "
                            + "no alternador. Atendimento na oficina ou socorro no local."),
            DocumentoConhecimento.novo(
                    "Alternador e sistema de carga",
                    "Serviços",
                    "Diagnosticamos luz de bateria acesa, bateria descarregando e falhas de carga. "
                            + "Verificamos alternador, correia e regulador de tensão com teste de carga."),
            DocumentoConhecimento.novo(
                    "Motor de partida (arranque)",
                    "Serviços",
                    "Consertamos e trocamos motor de partida. Sintomas comuns: carro não liga, clique "
                            + "no arranque ou partida lenta. Fazemos teste elétrico completo antes do serviço."),
            DocumentoConhecimento.novo(
                    "Chicote elétrico e fusíveis",
                    "Serviços",
                    "Reparo de chicote elétrico, curtos, mau contato e fusíveis queimados. Verificamos "
                            + "relés e aterramentos para eliminar falhas intermitentes em faróis, vidros e painel."),
            DocumentoConhecimento.novo(
                    "Política de socorro",
                    "Atendimento",
                    "O atendimento de socorro no local tem taxa fixa de R$ 50,00, além do valor do serviço. "
                            + "Os valores podem variar entre Pix e Cartão. Informe o endereço e o problema "
                            + "para estimarmos o atendimento."),
            DocumentoConhecimento.novo(
                    "Formas de pagamento",
                    "Pagamento",
                    "Aceitamos Pix e Cartão. Os valores podem variar entre as formas de pagamento; "
                            + "confirme o total no Pix e no Cartão antes de fechar o serviço."),
            DocumentoConhecimento.novo(
                    "Horário de funcionamento",
                    "Atendimento",
                    "Funcionamos de segunda a sexta, das 08:00 às 12:00 e das 13:30 às 18:00. "
                            + "Não abrimos aos sábados, domingos e feriados."));

    private final BaseConhecimentoRepository repositorio;

    public BaseConhecimentoSeeder(BaseConhecimentoRepository repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio não pode ser nulo");
    }

    @Override
    public void run(ApplicationArguments args) {
        popularSeVazio();
    }

    /**
     * Insere os documentos iniciais somente se a base estiver vazia.
     *
     * @return quantidade de documentos inseridos ({@code 0} quando já havia conteúdo)
     */
    public int popularSeVazio() {
        if (repositorio.contarDocumentos() > 0) {
            return 0;
        }
        DOCUMENTOS_INICIAIS.forEach(repositorio::salvar);
        return DOCUMENTOS_INICIAIS.size();
    }
}
