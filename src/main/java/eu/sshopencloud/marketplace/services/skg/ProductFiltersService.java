package eu.sshopencloud.marketplace.services.skg;

import org.springframework.stereotype.Service;

@Service
public class ProductFiltersService {

    public SkgFilters parse(String filter) {
        SkgFilters filters = new SkgFilters();
        if (filter == null || filter.isBlank()) {
            return filters;
        }
        for (String part : filter.split(",")) {
            int idx = part.indexOf(':');          // split on FIRST colon only
            if (idx <= 0 || idx == part.length() - 1) {
                throw new InvalidFilterFormatException(filter);
            }
            filters.addFilter(new SkgFilter(part.substring(0, idx).trim(),
                    part.substring(idx + 1).trim()));
        }
        return filters;
    }

}
