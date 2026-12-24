package example

import io.micronaut.objectstorage.bucket.{BucketOperations, ReactiveBucketOperations}
import jakarta.inject.{Named, Singleton}
import org.reactivestreams.Publisher
import reactor.core.publisher.Mono

//tag::beginclass[]
@Singleton
class BucketService(
  @Named("default") bucketOperations: BucketOperations[?],
  @Named("default") reactiveBucketOperations: ReactiveBucketOperations[?]
) {
//end::beginclass[]

  //tag::bucket-operations[]
  def manageBucket(name: String): Unit =
    bucketOperations.create(name)

    val exists = bucketOperations.exists(name)

    bucketOperations.retrieve(name).ifPresent(bucket => println(bucket.name))

    if exists then bucketOperations.delete(name)
  //end::bucket-operations[]

  //tag::reactive-bucket-operations[]
  def manageBucketReactive(name: String): Publisher[java.lang.Boolean] =
    val create = Mono.from(reactiveBucketOperations.create(name))
    val exists = Mono.from(reactiveBucketOperations.exists(name))

    create.`then`(exists)
  //end::reactive-bucket-operations[]

//tag::endclass[]
}
//end::endclass[]
