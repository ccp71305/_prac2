package com.inttra.mercury.search;

import lombok.extern.slf4j.Slf4j;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Slf4j
public class SearchIndex<T extends Searchable> {
    private final Map<String, T> searchStringToObject;

    public SearchIndex(List<T> searchObjects) {
        searchStringToObject = searchObjects.stream()
                .collect(Collectors.toMap(Searchable::getSearchString, Function.identity()));
    }
    
    public List<T> search(String searchBy, int maxResults) {
        return search(searchBy, any -> true, maxResults);
    }
    
    public List<T> search(String searchBy, Predicate<T> valueFilter, int maxResults) {
        return search(this.searchStringToObject, any -> true, searchBy, maxResults);
    }
    
    public List<T> search(Map<String, T> searchStringToObject, Predicate<T> valueFilter, String searchBy, int maxResults){
        return searchStringToObject.keySet().stream()
            .filter(searchStringKey -> searchStringKey.contains(searchBy))
            .filter(key -> valueFilter.test(searchStringToObject.get(key)))
            .sorted(new RelevancyComparator(searchBy))
            .limit(maxResults)
            .map(searchStringToObject::get)
            .collect(Collectors.toList());
    }


    /**
     * Relevancy calculated from position of searchBy in searchString of an object.
     * ABC|XYZ will be more relevant than XYZ|ABC if searchBy is ABC
     */
    static class RelevancyComparator implements Comparator<String> {
        private final String searchBy;

        RelevancyComparator(String searchBy) {
            this.searchBy = searchBy;
        }

        @Override
        public int compare(String searchString1, String searchString2) {
            int i1 = searchString1.indexOf(searchBy);
            int i2 = searchString2.indexOf(searchBy);

            if (i1 == i2) {
                return searchString1.compareTo(searchString2);
            } else if (i1 < i2) {
                return -1;
            } else {
                return 1;
            }
        }
    }
}
