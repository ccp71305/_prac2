package com.inttra.mercury.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class CollectionSupport {

	@SafeVarargs
	public static final <E> List<E> list(E... es) {
		if (es != null) {
			return Arrays.stream(es).filter(e -> e != null).collect(Collectors.toList());
		}
		else {
			return Collections.emptyList();
		}
	}
	
	@SafeVarargs
	public static final <E> List<E> mutableList(E... es) {
		if (es != null) {
			return new ArrayList<E>(list(es));
		}
		else {
			return new ArrayList<E>();
		}
	}
	
	@SafeVarargs
	public static final <E> Set<E> set(E... es) {
		HashSet<E> s = new HashSet<E>();
		if (es != null) {
			Arrays.stream(es).filter(e -> e != null).forEach(e -> s.add(e));
		}
		return s;
	}
	
	@SuppressWarnings("unchecked")
	public static final <T> Map<String, T> map(Object... kvs) {
		Map<String, T> m = new HashMap<String, T>();
		if (kvs != null) {
			if (kvs.length % 2 != 0) {
				throw new IllegalArgumentException("Uneven number of arguments!");
			}
			for (int i = 0, len = kvs.length; i < len; i += 2) {
				m.put(String.valueOf(kvs[i]), (T)kvs[i+1]);
			}
		}
		return m;
	}
	
	/**
	 * Apply f to each element in ts, returning the first non-null value found, or null
	 * if there are no non-null values.
	 */
	public static final <T, R> R firstOrNull(List<T> ts, Function<T, R> f) {
		if (ts != null) {
			for (T t : ts) {
				R r = f.apply(t);
				if (r != null || (r instanceof Collection && !((Collection<?>)r).isEmpty())) {
					return r;
				}
			}
		}
		return null;
	}
	
	/**
	 * Apply f to each element in ts in reverse order, returning the first-non null 
	 * value found, or null if there are no non-null values.
	 */
	public static final <T, R> R lastOrNull(List<T> ts, Function<T, R> f) {
		if (ts != null) {
			for (int i = ts.size() - 1; i >= 0; i--) {
				R r = f.apply(ts.get(i));
				if (r != null || (r instanceof Collection && !((Collection<?>)r).isEmpty())) {
					return r;
				}
			}
		}
		return null;
	}
	
	/**
	 * Apply f to each element in ts in order, returning all non-null values.
	 */
	public static final <T,R> List<R> allOrEmptyList(List<T> ts, Function<T, R> f) {
		if (ts != null) {
			return ts.stream().map(f).filter(x -> x != null).collect(Collectors.toList());
		}
		return Collections.emptyList();
	}
	
	public static <T> List<T> toList(final Iterable<T> iterable) {
	    return StreamSupport.stream(iterable.spliterator(), false).collect(Collectors.toList());
	}
	
	public static <T> List<T> toReversedList(final Iterable<T> iterable) {
		List<T> list = toList(iterable);
		Collections.reverse(list);
		return list;
	}
	
	public static <T> List<T> flatten(final List<List<T>> ts) {
		return Optional.ofNullable(ts).orElse(Collections.emptyList()).stream().flatMap(List::stream).collect(Collectors.toList());
	}

	public static <T> boolean collectionHas(final Collection<T> collection, T item) {
		if(collection != null && item != null) {
			return collection.stream().anyMatch(entry -> matchItem(entry, item));
		}
		return false;
	}

	private static <T> boolean matchItem(T itemA, T itemB) {
		return (itemB instanceof String) ? itemB.toString().equalsIgnoreCase(itemA.toString()) : itemB.equals(itemA);
	}
}
