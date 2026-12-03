package com.mdtl.appforge.template.dto.response;

import java.util.List;

public record GenerationPreviewResponse(Long applicationId, List<String> entities, int fileCount,
                                        List<GeneratedFile> files) {
}
