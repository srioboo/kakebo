package org.sirantar.kakebo.dataio.application.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ParsedMovement(int rowNumber, LocalDateTime date, String name, BigDecimal amount) {
}
