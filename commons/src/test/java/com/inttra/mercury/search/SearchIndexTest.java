package com.inttra.mercury.search;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class SearchIndexTest {
    private final List<Entity> searchObjects = Arrays.asList(
            new Entity("ABC", "XYZ"),
            new Entity("XYZ", "ABC"),
            new Entity("AAA", "ZZZ")
    );
    private final SearchIndex<Entity> searchIndex = new SearchIndex<>(searchObjects);

    @Test
    public void shouldFindRelevantResults() {
        List<Entity> found = searchIndex.search("ABC", 20);
        assertThat(found).isNotEmpty().hasSize(2);
        assertThat(found).containsExactly(searchObjects.get(0), searchObjects.get(1));
    }

    @Test
    public void shouldReturnEmptyListIfNothingFound() {
        List<Entity> found = searchIndex.search("CCC", 20);
        assertThat(found).isEmpty();
    }

    @Test
    public void shouldLimitResultsCount() {
        List<Entity> found = searchIndex.search("A", 1);
        assertThat(found).isNotEmpty().hasSize(1);
    }

    @Test
    public void shouldFailInitIfSearchableImplementedIncorrectly() {
        class IncorrectEntity implements Searchable {

            @Override
            public String getSearchString() {
                return "Always the same string";
            }
        }

        assertThatThrownBy(() -> new SearchIndex<>(Arrays.asList(new IncorrectEntity(), new IncorrectEntity())))
            .isInstanceOf(IllegalStateException.class);
    }

    private static class Entity implements Searchable {
        private final String property1;
        private final String property2;

        private Entity(String property1, String property2) {
            this.property1 = property1;
            this.property2 = property2;
        }

        @Override
        public String getSearchString() {
            return property1 + "|" + property2;
        }

        @Override
        public String toString() {
            return getSearchString();
        }
    }
}
