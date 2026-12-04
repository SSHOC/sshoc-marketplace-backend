package eu.sshopencloud.marketplace.services.skg;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProductFiltersService {

    public List<SkgFilter> parse(String filter) {
        if (filter == null || filter.isBlank()) {
            return List.of();
        }
        List<SkgFilter> result = new ArrayList<>();
        for (String part : filter.split(",")) {
            int idx = part.indexOf(':');          // split on FIRST colon only
            if (idx <= 0 || idx == part.length() - 1) {
                throw new IllegalArgumentException("Invalid filter: " + part);
            }
            result.add(new SkgFilter(part.substring(0, idx).trim(),
                    part.substring(idx + 1).trim()));
        }
        return result;
    }

}
