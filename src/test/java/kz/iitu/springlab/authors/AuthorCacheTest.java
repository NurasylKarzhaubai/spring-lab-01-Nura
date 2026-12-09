package kz.iitu.springlab.authors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Lab 13, task 1: the cache works through the Spring proxy, and the update path evicts.
 * The update writes the same name and country back, so the seeded data does not change.
 */
@SpringBootTest
class AuthorCacheTest {

    @Autowired AuthorService service;
    @Autowired CacheManager cacheManager;

    @Test
    void aReadIsCachedAndAnUpdateEvictsIt() {
        Cache cache = cacheManager.getCache("authors");
        assertThat(cache).isNotNull();
        cache.clear();

        AuthorDto first = service.byId(1L);
        assertThat(cache.get(1L, AuthorDto.class)).isEqualTo(first);
        assertThat(service.byId(1L)).isSameAs(first);          // the second read is the cached object

        service.update(1L, first.name(), first.country());
        assertThat(cache.get(1L)).isNull();                    // evicted
    }
}
