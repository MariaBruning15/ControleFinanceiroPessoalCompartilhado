
package com.ifpr.backend.controller;

import java.time.YearMonth;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.backend.dto.AnaliseIAResponseDTO;
import com.ifpr.backend.dto.RelatorioMensalDTO;
import com.ifpr.backend.service.GeminiService;
import com.ifpr.backend.service.RelatorioService;

@RestController
@RequestMapping("/carteiras/{carteiraId}/relatorios")
public class AnaliseIAController {

    private final RelatorioService relatorioService;
    private final GeminiService geminiService;

    public AnaliseIAController(
            RelatorioService relatorioService,
            GeminiService geminiService) {

        this.relatorioService = relatorioService;
        this.geminiService = geminiService;
    }

    @PostMapping("/analise-ia")
    public ResponseEntity<AnaliseIAResponseDTO> analisarRelatorio(
            @PathVariable("carteiraId") UUID carteiraId,

            @RequestParam(value = "mes", required = false)
            @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes,

            @RequestHeader("X-Usuario-Id") UUID usuarioId) {

        // Define o mês da análise.
        YearMonth alvo = mes != null ? mes : YearMonth.now();

        // Busca os dados financeiros e valida o acesso do usuário.
        RelatorioMensalDTO relatorio =
                relatorioService.gerarResumoMensal(
                        carteiraId,
                        usuarioId,
                        alvo
                );

        // Envia o relatório para o Gemini.
        String analise = geminiService.analisarRelatorio(relatorio);

        // Retorna a análise para o frontend.
        AnaliseIAResponseDTO resposta =
                new AnaliseIAResponseDTO(
                        analise,
                        "Gemini"
                );

        return ResponseEntity.ok(resposta);
    }
}
