import { ResourceResolver } from "java:io.micronaut.core.io";
import { TaskExecutors } from "java:io.micronaut.scheduling";
import { ExecuteOn } from "java:io.micronaut.scheduling.annotation";
import { Singleton } from "java:jakarta.inject";
import { InputStream } from "java:java.io";

//tag::class[]
@Singleton
export class LogoService {

    constructor(private readonly resourceResolver: ResourceResolver) { // <1>
    }

    @ExecuteOn(TaskExecutors.BLOCKING)
    retrieveLogo(): InputStream | null {
        return this.resourceResolver.getResourceAsStream("pictures://avatars/logo.png").orElse(null); // <2>
    }
}
//end::class[]
