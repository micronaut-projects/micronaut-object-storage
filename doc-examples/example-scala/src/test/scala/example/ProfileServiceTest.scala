package example

import io.micronaut.context.annotation.Property
import io.micronaut.objectstorage.ObjectStorageOperations
import io.micronaut.objectstorage.request.UploadRequest
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertEquals, assertTrue}
import org.junit.jupiter.api.Test

import java.io.{ByteArrayInputStream, ByteArrayOutputStream}
import java.nio.file.Files

@Property(name = "micronaut.object-storage.local.default.enabled", value = "true")
@MicronautTest(startApplication = false)
class ProfileServiceTest(profileService: ProfileService, objectStorage: ObjectStorageOperations[?, ?, ?]):

  private val userId = "user123"

  @Test
  def itSavesRetrievesAndDeletesPictures(): Unit =
    val picture = Files.writeString(Files.createTempFile("picture", ".txt"), "micronaut")
    val fileName = picture.getFileName.toString
    assertTrue(profileService.retrieveProfilePicture(userId, fileName).isEmpty)

    assertEquals(s"$userId/$fileName", profileService.saveProfilePicture(userId, picture))
    assertEquals(Some("micronaut"), profileService.retrieveProfilePicture(userId, fileName).map(Files.readString))

    profileService.deleteProfilePicture(userId, fileName)
    assertTrue(profileService.retrieveProfilePicture(userId, fileName).isEmpty)

  @Test
  def itSavesAnInputStream(): Unit =
    val bytes = "micronaut".getBytes
    assertEquals(s"$userId/profile.jpg", profileService.saveProfilePicture(userId, ByteArrayInputStream(bytes), bytes.length))
    assertEquals(Some("micronaut"), profileService.retrieveProfilePicture(userId, "profile.jpg").map(Files.readString))
    objectStorage.delete(s"$userId/profile.jpg")

  @Test
  def itListsEveryPage(): Unit =
    val keys = (1 to 5).map(number => s"paged/$number.jpg")
    for key <- keys :+ "other/1.jpg" do objectStorage.upload(UploadRequest.fromBytes("micronaut".getBytes, key))

    val output = ByteArrayOutputStream()
    Console.withOut(output)(profileService.listProfilePicturesByPage("paged"))

    assertEquals(keys.map(key => s"Found: $key"), output.toString.linesIterator.toSeq.sorted)
