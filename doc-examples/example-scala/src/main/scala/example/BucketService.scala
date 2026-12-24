package example

import io.micronaut.objectstorage.bucket.{BucketOperations, ReactiveBucketOperations}
import jakarta.inject.{Named, Singleton}
import org.reactivestreams.Publisher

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
  def manageBucketReactive(name: String): Unit =
    val create: Publisher[Void] = reactiveBucketOperations.create(name)
    val exists: Publisher[java.lang.Boolean] = reactiveBucketOperations.exists(name)
  //end::reactive-bucket-operations[]

//tag::endclass[]
}
//end::endclass[]
