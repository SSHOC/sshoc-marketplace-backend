package eu.sshopencloud.marketplace.services.skg;

import java.util.ArrayList;
import java.util.List;


public class SkgFilters {

    private List<SkgFilter> filters = new ArrayList<>();

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        for (SkgFilter filter : filters) {
            builder.append("filter="+filter.key() + ":" + filter.value());
            builder.append("&");
        }
        return builder.deleteCharAt(builder.length() - 1).toString();
    }

    public List<SkgFilter> getFilters() {
        return filters;
    }

    public void  addFilter(SkgFilter filter) {
        filters.add(filter);
    }
}
