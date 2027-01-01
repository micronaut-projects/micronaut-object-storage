package io.micronaut.objectstorage.range

import spock.lang.Specification

class ByteRangeSpec extends Specification {

    void '#range is the HTTP range #header'() {
        expect:
        range.toString() == header

        where:
        range                            | header
        ByteRange.of(0, 1)               | 'bytes=0-0'
        ByteRange.of(5, 10)              | 'bytes=5-14'
        ByteRange.from(5)                | 'bytes=5-'
        ByteRange.last(5)                | 'bytes=-5'
        ByteRange.of(0, Long.MAX_VALUE)  | "bytes=0-${Long.MAX_VALUE - 1}"
        ByteRange.of(Long.MAX_VALUE, 1)  | "bytes=${Long.MAX_VALUE}-${Long.MAX_VALUE}"
    }

    void '#range selects #expected of an object with #size bytes'() {
        expect:
        range.resolve(size) == Optional.ofNullable(expected)

        where:
        range                           | size | expected
        ByteRange.of(0, 5)              | 9    | new ContentRange(0, 5, 9)
        ByteRange.of(5, 100)            | 9    | new ContentRange(5, 4, 9)
        ByteRange.of(1, Long.MAX_VALUE) | 9    | new ContentRange(1, 8, 9)
        ByteRange.of(9, 1)              | 9    | null
        ByteRange.from(8)               | 9    | new ContentRange(8, 1, 9)
        ByteRange.from(9)               | 9    | null
        ByteRange.last(4)               | 9    | new ContentRange(5, 4, 9)
        ByteRange.last(100)             | 9    | new ContentRange(0, 9, 9)
        ByteRange.of(0, 1)              | 0    | null
        ByteRange.from(0)               | 0    | null
        ByteRange.last(1)               | 0    | null
    }

    void 'a range cannot have the offset #offset and the length #length'() {
        when:
        new ByteRange(offset, length)

        then:
        thrown(IllegalArgumentException)

        where:
        offset         | length
        null           | null
        -1L            | 1L
        -1L            | null
        0L             | 0L
        null           | 0L
        null           | -1L
        Long.MAX_VALUE | 2L
    }

    void 'a content range is the value of an HTTP header'() {
        expect:
        new ContentRange(5, 4, 9).toString() == 'bytes 5-8/9'
    }

    void 'a content range cannot have the offset #offset, the length #length and the object size #size'() {
        when:
        new ContentRange(offset, length, size)

        then:
        thrown(IllegalArgumentException)

        where:
        offset | length         | size
        -1     | 1              | 9
        0      | 0              | 9
        5      | 5              | 9
        1      | Long.MAX_VALUE | 9
        1      | 1              | Long.MIN_VALUE
    }
}
