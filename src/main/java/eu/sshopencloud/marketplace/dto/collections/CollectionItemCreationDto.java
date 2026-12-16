package eu.sshopencloud.marketplace.dto.collections;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Dto containing information about an item to add to a collection
 */
@Data
@NoArgsConstructor
public class CollectionItemCreationDto {

    private String persistentId;
}
