package eu.sshopencloud.marketplace.mappers.collections;

import eu.sshopencloud.marketplace.dto.PageCoords;
import eu.sshopencloud.marketplace.dto.auth.UserDto;
import eu.sshopencloud.marketplace.dto.collections.*;
import eu.sshopencloud.marketplace.mappers.actors.ActorMapper;
import eu.sshopencloud.marketplace.mappers.actors.ActorRoleMapper;
import eu.sshopencloud.marketplace.mappers.auth.UserMapper;
import eu.sshopencloud.marketplace.mappers.vocabularies.ConceptBasicMapper;
import eu.sshopencloud.marketplace.model.auth.User;
import eu.sshopencloud.marketplace.model.collections.Collection;
import eu.sshopencloud.marketplace.model.collections.CollectionItem;
import eu.sshopencloud.marketplace.model.items.Item;
import eu.sshopencloud.marketplace.model.items.VersionedItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Mapper used of single collection. It maps collection items too.
 */
public class CollectionMapper {

    public static final CollectionMapper INSTANCE = new CollectionMapper();

    private CollectionMapper() {
    }

    public CollectionDto toDto(Collection collection, PageCoords pageCoords) {
        return toDto(collection, pageCoords, false);
    }

    public CollectionDto toDto(Collection collection, PageCoords pageCoords, boolean suggested) {
        if (collection == null) {
            return null;
        }

        CollectionDto collectionDto = new CollectionDto();

        collectionDto.setId(collection.getId());
        collectionDto.setTitle(collection.getTitle());
        collectionDto.setDescription(collection.getDescription());
        collectionDto.setVisible(collection.isVisible());
        collectionDto.setOwner(UserMapper.INSTANCE.toPublicUserDto(collection.getOwner()));

        collectionDto.setThumbnail(mapCollectionThumbnail(collection));
        List<CollectionItemDto> collectionItemDtos = mapCollectionItems(collection, pageCoords, suggested);

        int hits = countCollectionItems(collection, suggested);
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
        collectionDto.setSuggestionsCount(countSuggestions(collection));

        collectionDto.setContributors(mapCollectionContributors(collection));
        return collectionDto;
    }


    private List<CollectionItemDto> mapCollectionItems(Collection collection, PageCoords pageCoords, boolean suggested) {
        List<CollectionItem> collectionItems = getPage(filterCollectionItems(collection, suggested), pageCoords.getPage(),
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
                collectionItemDto.setSuggestedBy(UserMapper.INSTANCE.toPublicUserDto(collectionItem.getSuggestedBy()));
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

    private List<CollectionItem> filterCollectionItems(Collection collection, boolean suggested) {
        return collection.getCollectionItems().stream()
                .filter(item -> item.isSuggested() == suggested)
                .collect(Collectors.toList());
    }

    private int countCollectionItems(Collection collection, boolean suggested) {
        return (int) collection.getCollectionItems().stream()
                .filter(item -> item.isSuggested() == suggested)
                .count();
    }

    private int countSuggestions(Collection collection) {
        return (int) collection.getCollectionItems().stream()
                .filter(CollectionItem::isSuggested)
                .count();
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
