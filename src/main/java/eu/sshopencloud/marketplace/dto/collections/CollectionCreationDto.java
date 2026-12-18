package eu.sshopencloud.marketplace.dto.collections;

import eu.sshopencloud.marketplace.dto.items.ItemMediaCore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO containing information about collection that is about to be created
 */
@Data
@NoArgsConstructor
public class CollectionCreationDto {

    private String title;

    private String description;

    @Schema(description = "Only used when creating a collection; ignored on update")
    private List<String> containedItems = new ArrayList<>();

    private boolean visible;

    private ItemMediaCore thumbnail;

    private List<CollectionCreationContributorDto> contributors = new ArrayList<>();
}
