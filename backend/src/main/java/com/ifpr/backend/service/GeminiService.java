
package com.ifpr.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.ifpr.backend.dto.RelatorioMensalDTO;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.HttpStatusCodeException;

import java.util.Map;

@Service
public class GeminiService {

    private final RestClient restClient;

    @Value("${gemini.api-key:}")
    private String apiKey;

    @Value("${gemini.model:gemini-3.8-flash}")
    private String model;

    public GeminiService() {
    this.restClient = RestClient.builder()
            .baseUrl("https://generativelanguage.googleapis.com")
            .build();
}

    
    public String analisarRelatorio(RelatorioMensalDTO relatorio) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "A chave da API Gemini não foi configurada."
            );
        }

        StringBuilder dados = new StringBuilder();

        dados.append("Relatório financeiro mensal\n");
        dados.append("Carteira: ").append(relatorio.carteiraNome()).append("\n");
        dados.append("Mês: ").append(relatorio.mes()).append("\n");

        dados.append("\nRESUMO FINANCEIRO:\n");
        dados.append("Saldo inicial: ").append(relatorio.saldoInicial()).append("\n");
        dados.append("Total de receitas: ").append(relatorio.totalReceitas()).append("\n");
        dados.append("Total de despesas: ").append(relatorio.totalDespesas()).append("\n");
        dados.append("Resultado do mês: ").append(relatorio.resultadoMes()).append("\n");
        dados.append("Saldo final: ").append(relatorio.saldoFinal()).append("\n");

        dados.append("\nCOMPARAÇÃO COM O MÊS ANTERIOR:\n");
        dados.append("Receitas anteriores: ")
                .append(relatorio.receitasMesAnterior()).append("\n");
        dados.append("Despesas anteriores: ")
                .append(relatorio.despesasMesAnterior()).append("\n");

        dados.append("\nGASTOS POR CATEGORIA:\n");

        if (relatorio.porCategoria() != null) {
            relatorio.porCategoria().forEach(categoria -> {
                dados.append("- ")
                        .append(categoria.categoria())
                        .append(" (")
                        .append(categoria.tipo())
                        .append("): R$ ")
                        .append(categoria.total())
                        .append(" - ")
                        .append(categoria.percentual())
                        .append("%\n");
            });
        }

        dados.append("\nMAIORES DESPESAS:\n");

        if (relatorio.maioresDespesas() != null) {
            relatorio.maioresDespesas().forEach(despesa -> {
                dados.append("- ")
                        .append(despesa.descricao())
                        .append(": R$ ")
                        .append(despesa.valor())
                        .append(" (")
                        .append(despesa.categoria())
                        .append(")\n");
            });
        }

        String prompt = """
                Você é um assistente financeiro integrado ao sistema Mercúrio.

                Analise os dados financeiros fornecidos e produza um relatório
                em português brasileiro, com linguagem simples e objetiva.

                Sua resposta deve conter:

                1. Resumo da situação financeira do mês.
                2. Análise das receitas e despesas.
                3. Identificação das categorias que mais consomem dinheiro.
                4. Comparação com o mês anterior.
                5. Pontos positivos e pontos de atenção.
                6. Sugestões práticas para melhorar a organização financeira.

                Regras:
                - Utilize somente os valores apresentados nos dados.
                - Não invente transações ou valores.
                - Não confunda receitas com despesas.
                - Não apresente suposições como fatos.
                - Se faltarem dados, informe essa limitação.
                - Não recomende investimentos específicos.
                - Formate a resposta com títulos e tópicos.

                DADOS DO RELATÓRIO:

                """ + dados;

        try {
            Map<String, Object> request = Map.of(
                    "model", model,
                    "input", prompt
            );

            JsonNode response = restClient.post()
                    .uri("/v1beta/interactions")
                    .header("x-goog-api-key", apiKey)
                    .body(request)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null) {
                throw new IllegalStateException(
                        "O Gemini retornou uma resposta vazia."
                );
            }

            // Procura o texto gerado na resposta da API.
            for (JsonNode step : response.path("steps")) {
                if ("model_output".equals(step.path("type").asText())) {
                    for (JsonNode content : step.path("content")) {
                        String texto = content.path("text").asText("");

                        if (!texto.isBlank()) {
                            return texto;
                        }
                    }
                }
            }

            // Compatibilidade caso a resposta contenha output_text diretamente.
            String outputText = response.path("output_text").asText("");

            if (!outputText.isBlank()) {
                return outputText;
            }

            throw new IllegalStateException(
                    "Não foi possível encontrar o texto gerado pelo Gemini."
            );

        } catch (HttpStatusCodeException e) {
            throw new IllegalStateException(
                    "Erro na API Gemini. Código HTTP: " + e.getStatusCode(),
                    e
            );

        } catch (RestClientException e) {
            throw new IllegalStateException(
                    "Não foi possível conectar à API Gemini.",
                    e
            );
        }
    }
}
