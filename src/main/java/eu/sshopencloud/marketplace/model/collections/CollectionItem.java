package eu.sshopencloud.marketplace.model.collections;

import java.time.ZonedDateTime;

import org.springframework.lang.Nullable;

import eu.sshopencloud.marketplace.model.auth.User;
import eu.sshopencloud.marketplace.model.items.Item;
import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name="collection_items")
@Data
public class CollectionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "collection_item_generator")
    @SequenceGenerator(name = "collection_item_generator", sequenceName = "collection_item_id_seq", allocationSize = 1)
    private Long id;

    @ManyToOne
    private Collection collection;

    @ManyToOne
    private Item item;

    private boolean isSuggested;

    private String comment;

    // who suggested the item and when - only populated for suggested items
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "suggested_by_id")
    @Nullable
    private User suggestedBy;

    @Column
    @Nullable
    private ZonedDateTime suggestedAt;
}
