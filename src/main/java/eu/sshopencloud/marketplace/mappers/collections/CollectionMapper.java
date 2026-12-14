package eu.sshopencloud.marketplace.mappers.collections;

import eu.sshopencloud.marketplace.dto.PageCoords;
import eu.sshopencloud.marketplace.dto.auth.UserDto;
import eu.sshopencloud.marketplace.dto.collections.*;
import eu.sshopencloud.marketplace.mappers.actors.ActorMapper;
import eu.sshopencloud.marketplace.mappers.actors.ActorRoleMapper;
import eu.sshopencloud.marketplace.mappers.vocabularies.ConceptBasicMapper;
import eu.sshopencloud.marketplace.model.auth.User;
import eu.sshopencloud.marketplace.model.collections.Collection;
import eu.sshopencloud.marketplace.model.collections.CollectionItem;
import eu.sshopencloud.marketplace.model.items.Item;
import eu.sshopencloud.marketplace.model.items.VersionedItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mapper used of single collection. It maps collection items too.
 */
public class CollectionMapper {

    public static final CollectionMapper INSTANCE = new CollectionMapper();

    private CollectionMapper() {
    }

    public CollectionDto toDto(Collection collection, PageCoords pageCoords) {
        if (collection == null) {
            return null;
        }

        CollectionDto collectionDto = new CollectionDto();

        collectionDto.setId(collection.getId());
        collectionDto.setTitle(collection.getTitle());
        collectionDto.setDescription(collection.getDescription());
        collectionDto.setVisible(collection.isVisible());

        collectionDto.setThumbnail(mapCollectionThumbnail(collection));
        List<CollectionItemDto> collectionItemDtos = mapCollectionItems(collection, pageCoords);

        int hits = collection.getCollectionItems().size();
        int perpage = pageCoords.getPerpage();

        collectionDto.setCollectionItems(PaginatedCollectionItems.builder()
                .items(collectionItemDtos)
                .count(collectionItemDtos.size())
                .hits(hits)
                .page(pageCoords.getPage())
                .perpage(perpage)
                .pages((hits + perpage - 1) / perpage)
                .build());

        collectionDto.setCreatedAt(collection.getCreatedAt());
        collectionDto.setUpdatedAt(collection.getUpdatedAt());
        collectionDto.setRecommended(collection.isRecommended());

        collectionDto.setContributors(mapCollectionContributors(collection));
        return collectionDto;
    }


    private List<CollectionItemDto> mapCollectionItems(Collection collection, PageCoords pageCoords) {
        List<CollectionItem> collectionItems = getPage(collection.getCollectionItems(), pageCoords.getPage(),
                pageCoords.getPerpage());
        List<CollectionItemDto> collectionItemDtos = new ArrayList<>();
        collectionItems.forEach(collectionItem -> {
            CollectionItemDto collectionItemDto = new CollectionItemDto();
            collectionItemDto.setId(collectionItem.getId());
            collectionItemDto.setPersistentId(collectionItem.getItem().getPersistentId());
            collectionItemDto.setComment(collectionItem.getComment());
            collectionItemDto.setSuggested(collectionItem.isSuggested());
            if (collectionItem.isSuggested()) {
                // the suggester is only exposed while the suggestion is pending -
                // once approved the item is a regular collection item
                collectionItemDto.setSuggestedBy(toSuggestedByDto(collectionItem.getSuggestedBy()));
                collectionItemDto.setSuggestedAt(collectionItem.getSuggestedAt());
            }

            // the collection item stores the item version that was current when
            // the item was added, but the frontend links items by persistentId,
            // which opens the current version - so the display fields must come
            // from the current version, not the stored one
            Item currentItem = resolveCurrentVersion(collectionItem.getItem());
            collectionItemDto.setTitle(currentItem.getLabel());
            collectionItemDto.setDescription(currentItem.getDescription());
            collectionItemDto.setType(currentItem.getCategory().getLabel());
            collectionItemDto.setCategory(currentItem.getCategory().getValue());
            collectionItemDtos.add(collectionItemDto);
        });

        return collectionItemDtos;
    }

    private UserDto toSuggestedByDto(User user) {
        if (user == null) {
            return null;
        }
        // deliberately only the public identity fields - email and account
        // metadata (role, status, config) must not be exposed here
        UserDto suggestedByDto = new UserDto();
        suggestedByDto.setId(user.getId());
        suggestedByDto.setUsername(user.getUsername());
        suggestedByDto.setDisplayName(user.getDisplayName());
        return suggestedByDto;
    }

    private Item resolveCurrentVersion(Item item) {
        VersionedItem versionedItem = item.getVersionedItem();
        if (versionedItem == null || versionedItem.getCurrentVersion() == null) {
            // fall back to the version stored on the collection item
            return item;
        }
        return versionedItem.getCurrentVersion();
    }

    private CollectionThumbnailDto mapCollectionThumbnail(Collection collection) {
        if (collection.getThumbnail() == null) return null;
        
        CollectionThumbnailDto collectionThumbnailDto = new CollectionThumbnailDto();
        
        collectionThumbnailDto.setCaption(collection.getThumbnail().getCaption());
        collectionThumbnailDto.setMediaId(collection.getThumbnail().getThumbnailId());
        
        if (collection.getThumbnail().getConcept() != null) {
            collectionThumbnailDto.setConcept(ConceptBasicMapper.INSTANCE.toDto(collection.getThumbnail().getConcept()));
        }        
        
        return collectionThumbnailDto;
    }

    private List<CollectionContributorDto> mapCollectionContributors(Collection collection) {
        List<CollectionContributorDto> collectionContributors = new ArrayList<>();

        collection.getContributors().forEach(contributor -> {
            CollectionContributorDto collectionContributorDto = new CollectionContributorDto();

            collectionContributorDto.setActor(ActorMapper.INSTANCE.toDto(contributor.getActor()));
            collectionContributorDto.setRole(ActorRoleMapper.INSTANCE.toDto(contributor.getRole()));

            collectionContributors.add(collectionContributorDto);
        });
        return  collectionContributors;
    }

    public List<CollectionItem> getPage(List<CollectionItem> collectionItems, int pageNumber, int pageSize) {
        if (collectionItems == null || collectionItems.isEmpty()) {
            return Collections.emptyList();
        }

        int fromIndex = (pageNumber - 1) * pageSize;
        if (fromIndex >= collectionItems.size() || fromIndex < 0) {
            return Collections.emptyList();
        }
        int toIndex = Math.min(fromIndex + pageSize, collectionItems.size());
        return collectionItems.subList(fromIndex, toIndex);
    }
}
