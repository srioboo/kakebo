package org.sirantar.kakebo.dataio.application.dto;

import java.util.List;

public record ParsedFile(List<ParsedMovement> movements, List<ImportRowError> errors) {
}
