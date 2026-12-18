package eu.sshopencloud.marketplace.services.collections;

import eu.sshopencloud.marketplace.domain.media.MediaStorageService;
import eu.sshopencloud.marketplace.domain.media.exception.MediaNotAvailableException;
import eu.sshopencloud.marketplace.dto.PageCoords;
import eu.sshopencloud.marketplace.dto.collections.*;
import eu.sshopencloud.marketplace.dto.inbox.MessageDto;
import eu.sshopencloud.marketplace.mappers.collections.CollectionListMapper;
import eu.sshopencloud.marketplace.mappers.collections.CollectionMapper;
import eu.sshopencloud.marketplace.model.auth.User;
import eu.sshopencloud.marketplace.model.collections.Collection;
import eu.sshopencloud.marketplace.model.collections.CollectionContributor;
import eu.sshopencloud.marketplace.model.collections.CollectionItem;
import eu.sshopencloud.marketplace.model.items.VersionedItem;
import eu.sshopencloud.marketplace.repositories.collections.CollectionContributorCriteriaRepository;
import eu.sshopencloud.marketplace.repositories.collections.CollectionRepository;
import eu.sshopencloud.marketplace.repositories.items.VersionedItemRepository;
import eu.sshopencloud.marketplace.services.auth.LoggedInUserHolder;
import eu.sshopencloud.marketplace.services.inbox.MessagesService;
import eu.sshopencloud.marketplace.services.search.IndexCollectionService;
import eu.sshopencloud.marketplace.services.search.IndexItemService;
import eu.sshopencloud.marketplace.services.text.LineBreakConverter;
import eu.sshopencloud.marketplace.services.text.MarkdownConverter;
import eu.sshopencloud.marketplace.validators.ValidationException;
import eu.sshopencloud.marketplace.validators.collections.CollectionFactory;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BeanPropertyBindingResult;

import java.time.ZonedDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Objects;


@Service
@Transactional
@Slf4j
@RequiredArgsConstructor
public class CollectionService {

    private final CollectionRepository collectionRepository;
    private final VersionedItemRepository versionedItemRepository;
    private final IndexCollectionService indexCollectionService;
    private final IndexItemService indexItemService;
    private final MessagesService messagesService;
    private final CollectionFactory collectionFactory;
    private final MediaStorageService mediaStorageService;
    private final CollectionContributorCriteriaRepository collectionContributorCriteriaRepository;

    public CollectionDto createCollection(CollectionCreationDto collectionCore) {

        BeanPropertyBindingResult errors = new BeanPropertyBindingResult(collectionCore, "Collection");

        Collection collection = collectionFactory.create(collectionCore, errors);

        if (errors.hasErrors())
            throw new ValidationException(errors);

        collectionRepository.save(collection);
        indexCollectionService.indexCollection(collection);
        indexItemService.reIndexItemsInCollection(collection);

        return CollectionMapper.INSTANCE.toDto(collection, PageCoords.builder().page(1).perpage(20).build());
    }

    public PaginatedCollections getCollections(PageCoords pageCoords, CollectionsReadMode mode) {
        switch (mode) {
            case PUBLIC -> {
                return getPublicCollections(pageCoords);
            }
            case PRIVATE -> {
                return getUserPrivateCollections(pageCoords);
            }
            case OWNED_BY_CALLER -> {
                return getCollectionsOwnedByCaller(pageCoords);
            }
            default -> {
                return PaginatedCollections.builder().collections(Collections.emptyList()).count(0).hits(0).page(0).perpage(0).pages(0).build();
            }
        }
    }

       private PaginatedCollections toPaginatedCollections(Page<Collection> collections, PageCoords pageCoords) {
        return PaginatedCollections.builder()
                .collections(CollectionListMapper.INSTANCE.toDto(collections.getContent()))
                .count(collections.getContent().size())
                .hits(collections.getTotalElements())
                .page(pageCoords.getPage())
                .perpage(pageCoords.getPerpage())
                .pages(collections.getTotalPages())
                .build();
    }

    private PaginatedCollections getPublicCollections(PageCoords pageCoords) {
        Page<Collection> collections = collectionRepository.findAllByVisibleTrue(
                PageRequest.of(pageCoords.getPage() - 1, pageCoords.getPerpage()));
        return toPaginatedCollections(collections, pageCoords);
    }

    private PaginatedCollections getUserPrivateCollections(PageCoords pageCoords) {
        if (LoggedInUserHolder.getLoggedInUser() == null) {
            return emptyPaginatedCollections(pageCoords);
        }
        Page<Collection> collections = collectionRepository.findAllByOwnerAndVisible(
                LoggedInUserHolder.getLoggedInUser(), false,
                PageRequest.of(pageCoords.getPage() - 1, pageCoords.getPerpage()));
        return toPaginatedCollections(collections, pageCoords);
    }

    private PaginatedCollections getCollectionsOwnedByCaller(PageCoords pageCoords) {
        if (LoggedInUserHolder.getLoggedInUser() == null) {
            return emptyPaginatedCollections(pageCoords);
        }
        Page<Collection> collections = collectionRepository.findAllByOwner(
                LoggedInUserHolder.getLoggedInUser(),
                PageRequest.of(pageCoords.getPage() - 1, pageCoords.getPerpage()));
        return toPaginatedCollections(collections, pageCoords);
    }

    private PaginatedCollections emptyPaginatedCollections(PageCoords pageCoords) {
        return PaginatedCollections.builder()
                .collections(Collections.emptyList())
                .count(0)
                .hits(0)
                .page(pageCoords.getPage())
                .perpage(pageCoords.getPerpage())
                .pages(0)
                .build();
    }

    public CollectionDto getCollection(long id, PageCoords pageCoords, boolean suggested) {
        Collection collection =
                collectionRepository.findById(id).orElseThrow(() -> new EntityNotFoundException(String.format(
                        "Collection with id %s not found", id)));

        if (!collection.isVisible() &&!isCollectionUpdatePossible(collection)) {
            // identical 404 to a missing collection - do not reveal that a private
            // collection exists at this id
            throw new EntityNotFoundException(String.format("Collection with id %s not found", id));
        }

        if (suggested && !isCollectionSuggestionStatusPossibleToChange(collection)) {
            // pending suggestions (including the suggester's comments) are only
            // visible to the collection owner and moderators
            throw new AccessDeniedException("Access denied");
        }

        return CollectionMapper.INSTANCE.toDto(collection, pageCoords, suggested);
    }

    public CollectionDto updateCollection(long collectionId, CollectionCreationDto collectionCreationDto) {
        Collection collection =
                collectionRepository.findById(collectionId).orElseThrow(() -> new EntityNotFoundException(String.format("Collection with id %s not found", collectionId)));

        if (isCollectionUpdatePossible(collection)) {

            BeanPropertyBindingResult errors = new BeanPropertyBindingResult(collectionCreationDto, "Collection");

            UUID oldThumbnailId = collection.getThumbnail() != null ? collection.getThumbnail().getThumbnailId() : null;

            if (StringUtils.isBlank(collectionCreationDto.getTitle())) {
                errors.rejectValue("title", "field.required", "Title is required");
            } else {
                collection.setTitle(LineBreakConverter.removeLineBreaks(collectionCreationDto.getTitle()));
            }

            if (StringUtils.isBlank(collectionCreationDto.getDescription())) {
                errors.rejectValue("description", "field.required", "Description is required");
            } else {
                collection.setDescription(MarkdownConverter.convertHtmlToMarkdown(collectionCreationDto.getDescription()));
            }

            collection.setVisible(collectionCreationDto.isVisible());

            if (!collection.isVisible()) {
                // this ensures that if a collection is made private it will no longer
                // be recommended, because only public collections can be recommended
                collection.setRecommended(false);
            }
            
            collection.setUpdatedAt(ZonedDateTime.now());

            // this if/else allows us to remove a thumbnail from the collection
            // without it if the user set the thumbnail to null it would not be removed from the collection
            if (collectionCreationDto.getThumbnail() != null) {
                collectionFactory.createThumbnail(collectionCreationDto, collection, errors);
            } else {
                // orphanRemoval on the thumbnail association will delete the
                // row when the link is removed from the collection side — there is
                // no need to also null the owning side of the association
                collection.setThumbnail(null);
            }

            UUID newThumbnailId = collection.getThumbnail() != null ? collection.getThumbnail().getThumbnailId() : null;
            
            collectionFactory.createContributors(collectionCreationDto, collection, errors);

            if (errors.hasErrors()) {
                throw new ValidationException(errors);
            }

            try {
                // we've put both the link and unlink of the thumbnail inside this try/catch block
                // so that if the linking of the new one fails we can fall through to the catch
                // block and abort the update before we unlink the old one, otherwise we could end
                // up with a collection with no thumbnail if the new one fails to link.

                if (newThumbnailId != null && !newThumbnailId.equals(oldThumbnailId)) {
                    // if the new version has a thumbnail that is different to the old version
                    // then we need to increment the usage counter so that it doesn't get garbage
                    // collected in 2 hours time
                    mediaStorageService.linkToMedia(newThumbnailId);
                }

                if (oldThumbnailId != null && !oldThumbnailId.equals(newThumbnailId)) {
                    // if the collection had a thumbnail before and it has been changed or
                    // removed entirely then decrement the usage counter so it can be
                    // garbage collected if it is no longer used anywhere else
                    mediaStorageService.removeMediaLink(oldThumbnailId);
                }
            } catch (MediaNotAvailableException e) {
                // this should never happen because the call to collectionFactory.createThumbnail()
                // checks that the media is available before it will create the new thumbnail.
                // The only way we could get here is if the media was deleted in that short
                // period between the two calls, which is very unlikely, but we catch it and
                // raise an error if that is the case.
                errors.rejectValue(
                    "thumbnail.info.mediaId",
                    "field.invalid",
                    "The media with the given mediaId does not exist");

                throw new ValidationException(errors);
            }

            indexCollectionService.indexCollection(collection);

            return CollectionListMapper.INSTANCE.toDto(collection);
        } else {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void addSuggestionToCollection(long collectionId, CollectionSuggestionCreationDto suggestionCreationDto) {
        Collection collection =
                collectionRepository.findById(collectionId).orElseThrow(() -> new EntityNotFoundException(String.format("Collection with id %s not found", collectionId)));

        if (isCollectionSuggestionAddingPossible(collection)) {
            BeanPropertyBindingResult errors = new BeanPropertyBindingResult(suggestionCreationDto, "CollectionSuggestion");

            if (suggestionCreationDto.getItemPersistentId() == null) {
                errors.rejectValue("itemPersistentId", "field.required", "the item persistentId must be provided");
            } else if (!versionedItemRepository.existsById(suggestionCreationDto.getItemPersistentId())) {
                errors.rejectValue("itemPersistentId", "field.invalid",
                        String.format("item with persistentId %s does not exist", suggestionCreationDto.getItemPersistentId()));
            } else if (collection.getCollectionItems().stream()
                    .anyMatch(item -> item.getItem().getPersistentId().equals(suggestionCreationDto.getItemPersistentId()))) {
                errors.rejectValue("itemPersistentId", "field.invalid", "the item is already in the collection");
            }

            if (errors.hasErrors()) {
                throw new ValidationException(errors);
            }

            // this should never throw an exception because we have already checked that the
            // item exists, but we will throw an exception if it does not exist for some reason
            VersionedItem versionedItem =
                    versionedItemRepository.findById(suggestionCreationDto.getItemPersistentId()).orElseThrow(() -> new CollectionException("Provided persistentId does not exist"));

            CollectionItem collectionItem = new CollectionItem();
            collectionItem.setSuggested(true);
            collectionItem.setCollection(collection);
            collectionItem.setItem(versionedItem.getCurrentVersion());
            collectionItem.setComment(suggestionCreationDto.getComment());
            collectionItem.setSuggestedBy(LoggedInUserHolder.getLoggedInUser());
            collectionItem.setSuggestedAt(ZonedDateTime.now());
            collection.getCollectionItems().add(collectionItem);

            MessageDto messageDto = new MessageDto();
            messageDto.setContent("There is a new suggestion for your collection: " + collection.getTitle());

            messagesService.sendMessageToUser(messageDto, collection.getOwner());
        } else {
            throw new AccessDeniedException("Access denied");
        }
    }

    public void changeCollectionSuggestionStatus(long collectionId, long suggestionId, CollectionSuggestionStatusActionDto collectionSuggestionStatusActionDto) {
        Collection collection =
                collectionRepository.findById(collectionId).orElseThrow(() -> new EntityNotFoundException(String.format("Collection with id %s not found", collectionId)));

        if (!isCollectionSuggestionStatusPossibleToChange(collection)) {
            throw new AccessDeniedException("Access denied");
        }

        CollectionItem collectionItem = collection.getCollectionItems().stream()
                .filter(item -> item.getId().equals(suggestionId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException(String.format("Collection item with id %s not found in collection %s", suggestionId, collectionId)));

        if (!collectionItem.isSuggested()) {
            // the id refers to an approved item of the collection, not a pending suggestion
            BeanPropertyBindingResult errors = new BeanPropertyBindingResult(collectionSuggestionStatusActionDto, "CollectionSuggestionStatus");
            errors.rejectValue("action", "field.invalid", "the collection item with the given id is not a pending suggestion");
            throw new ValidationException(errors);
        }

        CollectionSuggestionStatusActionDto.ACTION action = collectionSuggestionStatusActionDto.getAction();

        if (action == CollectionSuggestionStatusActionDto.ACTION.APPROVE) {
            collectionItem.setSuggested(false);
            collectionItem.setComment(null);

            // the approved item now counts towards the collection's itemsCount in
            // the search index
            indexCollectionService.indexCollection(collection);
        }

        if (action == CollectionSuggestionStatusActionDto.ACTION.REJECT) {
            collection.getCollectionItems().remove(collectionItem);
        }
    }

    public void deleteCollection(long collectionId) {
        Optional<Collection> collection = collectionRepository.findById(collectionId);

        if (collection.isEmpty()) {
            throw new EntityNotFoundException(String.format("Collection with id %s not found", collectionId));
        }

        if (!isCollectionUpdatePossible(collection.get())) {
            throw new AccessDeniedException("Access denied");
        }

        if (collection.get().getThumbnail() != null) {
            // if the collection has a thumbnail, we need to remove the link to it so
            // that it can be garbage collected if it is no longer used anywhere else
            mediaStorageService.removeMediaLink(collection.get().getThumbnail().getThumbnailId());
        }

        // capture the CURRENT version ids of the items before deleting - their search
        // documents must stop referencing this collection. Note the CollectionItem's
        // stored version reference can be stale (the item may have been renamed since,
        // which deletes and re-creates its document), so the current version is the
        // one whose document actually exists.
        List<Long> collectionItemIds = collection.get().getCollectionItems().stream()
                .map(item -> item.getItem().getVersionedItem().getCurrentVersion())
                .filter(Objects::nonNull)
                .map(currentVersion -> currentVersion.getId())
                .distinct()
                .toList();

        collectionRepository.deleteById(collectionId);
        indexCollectionService.removeFromIndex(collection.get());
        indexItemService.removeOldValues(collectionItemIds, collectionId);
    }

    public CollectionRecommendedDto updateRecommendedStatus(long id, CollectionRecommendedDto dto) {

        BeanPropertyBindingResult errors = new BeanPropertyBindingResult(dto, "CollectionRecommended");

        if (dto.getRecommended() == null) {
            errors.rejectValue(
                "recommended",
                "field.required",
                "The recommended flag must be provided");
            throw new ValidationException(errors);
        }

        Collection collection = collectionRepository.findById(id)
            .orElseThrow(() -> new EntityNotFoundException(String.format("Collection with id %s not found", id)));

        if (dto.getRecommended() && !collection.isVisible()) {
            errors.rejectValue(
                "recommended",
                "field.invalid",
                "Only public collections can be recommended");
            throw new ValidationException(errors);
        }

        collection.setRecommended(dto.getRecommended());

        // update the collection's index document so search results reflect the
        // new flag immediately - indexCollection also removes the document when
        // the collection is not visible (e.g. clearing the flag on a private collection)
        indexCollectionService.indexCollection(collection);

        return new CollectionRecommendedDto(collection.isRecommended());
    }

    public CollectionDto addCollectionItem(long collectionId, CollectionItemCreationDto collectionItemCreationDto) {
        Collection collection =
                collectionRepository.findById(collectionId).orElseThrow(() -> new EntityNotFoundException(String.format("Collection with id %s not found", collectionId)));

        if (!isCollectionUpdatePossible(collection)) {
            throw new AccessDeniedException("Access denied");
        }

        BeanPropertyBindingResult errors = new BeanPropertyBindingResult(collectionItemCreationDto, "CollectionItem");

        if (StringUtils.isBlank(collectionItemCreationDto.getPersistentId())) {
            errors.rejectValue("persistentId", "field.required", "the item persistentId must be provided");
        } else if (!versionedItemRepository.existsById(collectionItemCreationDto.getPersistentId())) {
            errors.rejectValue("persistentId", "field.notExist",
                    String.format("item with persistentId %s does not exist", collectionItemCreationDto.getPersistentId()));
        } else if (collection.getCollectionItems().stream()
                .anyMatch(item -> item.getItem().getPersistentId().equals(collectionItemCreationDto.getPersistentId()))) {
            errors.rejectValue("persistentId", "field.invalid", "the item is already in the collection");
        }

        if (errors.hasErrors()) {
            throw new ValidationException(errors);
        }

        VersionedItem versionedItem = versionedItemRepository.findById(collectionItemCreationDto.getPersistentId())
                .orElseThrow(() -> new CollectionException("Provided persistentId does not exist"));

        CollectionItem collectionItem = new CollectionItem();
        collectionItem.setCollection(collection);
        collectionItem.setItem(versionedItem.getCurrentVersion());
        collection.getCollectionItems().add(collectionItem);

        collection.setUpdatedAt(ZonedDateTime.now());

        indexCollectionService.indexCollection(collection);
        indexItemService.reIndexItemsInCollection(collection);

        return CollectionMapper.INSTANCE.toDto(collection, PageCoords.builder().page(1).perpage(20).build());
    }

    public CollectionDto removeCollectionItem(long collectionId, String persistentId) {
        Collection collection =
                collectionRepository.findById(collectionId).orElseThrow(() -> new EntityNotFoundException(String.format("Collection with id %s not found", collectionId)));

        if (!isCollectionUpdatePossible(collection)) {
            throw new AccessDeniedException("Access denied");
        }

        // only approved items can be removed here - a pending suggestion changes
        // through the suggestion endpoints (removing one is a REJECT)
        CollectionItem collectionItem = collection.getCollectionItems().stream()
                .filter(item -> !item.isSuggested())
                .filter(item -> item.getItem().getPersistentId().equals(persistentId))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException(String.format("Item with persistentId %s not found in collection %s", persistentId, collectionId)));

        collection.getCollectionItems().remove(collectionItem);
        collection.setUpdatedAt(ZonedDateTime.now());

        indexCollectionService.indexCollection(collection);
        indexItemService.removeOldValues(List.of(collectionItem.getItem().getId()), collection.getId());

        return CollectionMapper.INSTANCE.toDto(collection, PageCoords.builder().page(1).perpage(20).build());
    }

    private boolean isCollectionUpdatePossible(Collection collection) {
        User user = LoggedInUserHolder.getLoggedInUser();

        if (user == null) return false;
        
        if (collection.getOwner().equals(user)) return true;

        return user.isModerator();
    }


    private boolean isCollectionSuggestionAddingPossible(Collection collection) {
        if(collection.isVisible() || collection.getOwner().equals(LoggedInUserHolder.getLoggedInUser())) {
            return true;
        }else{
            log.debug("It is not possible to add suggestions to the collection: {}", collection);
            return false;
        }
    }

    private boolean isCollectionSuggestionStatusPossibleToChange(Collection collection) {
        User user = LoggedInUserHolder.getLoggedInUser();

        if (user == null) return false;

        if (collection.getOwner().equals(user)) return true;

        return user.isModerator();
    }

    public boolean isContributorOfCollection(Long actorId) {
        return collectionContributorCriteriaRepository.existsByActorId(actorId);
    }

    public void removeActorFromAllCollections(Long actorId) {
        List<CollectionContributor> contributors = collectionContributorCriteriaRepository.findByActorId(actorId);
        if (contributors.isEmpty()) {
            return;
        }
        collectionContributorCriteriaRepository.deleteByActorId(actorId);
        
        // as far as I can see the contributors are not part of the solr document
        // for a collection so we won't need to reindex the collections here.
    }

    public enum CollectionsReadMode {
        PRIVATE, PUBLIC, OWNED_BY_CALLER
    }
}
