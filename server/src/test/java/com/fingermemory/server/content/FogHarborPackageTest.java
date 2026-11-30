package com.fingermemory.server.content;

import static org.assertj.core.api.Assertions.assertThat;

import com.fingermemory.server.adventure.CampaignPackage;
import com.fingermemory.server.adventure.CampaignReader;
import com.fingermemory.server.adventure.CampaignRules;
import com.fingermemory.server.adventure.AdventurePackageReader;
import java.io.InputStream;
import java.nio.file.StandardCopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.ObjectMapper;

class FogHarborPackageTest {
    @TempDir
    Path workspace;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void packageValidatesAndDeclaresTheThreeDayCampaign() throws Exception {
        Path archive = Path.of("..", "content", "fog-harbor", "fog-harbor-1.1.0.fmbook")
                .toAbsolutePath()
                .normalize();
        assertThat(Files.isRegularFile(archive)).isTrue();
        ContentPackageValidator validator =
                new ContentPackageValidator(objectMapper);
        try (InputStream input = Files.newInputStream(archive)) {
            ValidatedContentPackage validated = validator.validate(
                    input,
                    Files.size(archive),
                    archive.getFileName().toString(),
                    workspace,
                    "0.4.0");
            assertThat(validated.wordCount()).isGreaterThanOrEqualTo(12);
            assertThat(validated.nodeCount()).isGreaterThanOrEqualTo(50);
        }
        Path expanded = workspace.resolve("expanded");
        if (!Files.isDirectory(expanded)) {
            try (InputStream input = Files.newInputStream(archive);
                 java.util.zip.ZipInputStream zip =
                         new java.util.zip.ZipInputStream(input)) {
                java.util.zip.ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    Path target = expanded.resolve(entry.getName()).normalize();
                    assertThat(target.startsWith(expanded)).isTrue();
                    Files.createDirectories(target.getParent());
                    Files.copy(zip, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        CampaignPackage campaign =
                new CampaignReader(objectMapper).read(expanded);
        assertThat(campaign).isNotNull();
        assertThat(campaign.version().rulesVersion()).isEqualTo("campaign-v1");
        assertThat(campaign.days()).hasSize(3);
        assertThat(campaign.tasks()).hasSize(4);
        assertThat(CampaignRules.requireDay(campaign, 1).taskIds())
                .containsExactly("fog-rescue");
        assertThat(CampaignRules.requireDay(campaign, 2).taskIds())
                .containsExactly("post-road", "lamp-oil");
        assertThat(campaign.directives())
                .anyMatch(directive -> "serin-bell".equals(directive.directiveId()))
                .anyMatch(directive -> "lia-lamp".equals(directive.directiveId()));
        assertThat(campaign.directives().stream()
                .filter(directive -> "serin-bell".equals(directive.directiveId()))
                .findFirst()
                .orElseThrow()
                .timings())
                .containsExactly("before", "after");
        AdventurePackageReader.AdventurePackage story =
                new AdventurePackageReader(objectMapper)
                        .read(expanded);
        assertThat(story.nodes()).containsKeys(
                "harbor.breakwater-wait",
                "harbor.lighthouse-wait",
                "harbor.day2-route-fork",
                "harbor.two-ships-wait");
        assertThat(campaign.epilogues()).hasSize(2);
    }
}
