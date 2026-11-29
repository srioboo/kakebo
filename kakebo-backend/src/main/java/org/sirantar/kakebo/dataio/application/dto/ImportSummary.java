package org.sirantar.kakebo.dataio.application.dto;

import java.util.List;

public record ImportSummary(int importedCount, int skippedDuplicateCount, List<ImportRowError> errors) {
}
