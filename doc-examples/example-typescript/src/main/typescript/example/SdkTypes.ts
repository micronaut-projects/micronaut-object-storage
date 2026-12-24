// Remove this file once the type declarations of Micronaut Core have the members that a class of a library inherits from
// another package. Until then, the builders of S3ClientBuilderCustomizer and ObjectStorageClientBuilderCustomizer lack
// some of their methods where no source imports these packages.
import type { ClientBuilderBase } from "java:com.oracle.bmc.common";
import type { SdkClientBuilder } from "java:software.amazon.awssdk.core.client.builder";

export type SdkBuilders = ClientBuilderBase<any, any> | SdkClientBuilder;
