package example

import io.micronaut.core.io.ResourceResolver
import jakarta.inject.Singleton

import java.io.InputStream
import scala.jdk.OptionConverters.*

//tag::class[]
@Singleton
class LogoService(resourceResolver: ResourceResolver): // <1>

  def retrieveLogo(): Option[InputStream] =
    resourceResolver.getResourceAsStream("pictures://avatars/logo.png").toScala // <2>
//end::class[]
