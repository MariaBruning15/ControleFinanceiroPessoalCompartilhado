
package com.ifpr.backend.dto;

import jakarta.validation.constraints.NotNull;
import java.time.YearMonth;
import java.util.UUID;

public record AnaliseIARequestDTO(

        @NotNull(message = "O ID da carteira é obrigatório")
        UUID carteiraId,

        @NotNull(message = "O mês de referência é obrigatório")
        YearMonth mes

) {}
