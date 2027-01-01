import { LoggedMessages } from "java:example";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Files, Path } from "java:java.nio.file";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { ProfileService } from "./ProfileService";

const USER_ID = "user123";

// The LocalStack container and its S3 properties come from the Java example.LocalStackTestConfigurer
// (@ContextConfigurer, src/test/java) of the "ec2" environment.
@MicronautTest({ environments: ["ec2"] })
export class ProfileServiceTest {

    @Inject private readonly service!: ProfileService;

    @Test
    async itWorks(): Promise<void> {
        const path = this.picture();
        const fileName = path.getFileName().toString();
        Assertions.assertNull(await this.service.retrieveProfilePicture(USER_ID, fileName));

        Assertions.assertEquals(`${USER_ID}/${fileName}`, await this.service.saveProfilePicture(USER_ID, path));
        const retrieved = await this.service.retrieveProfilePicture(USER_ID, fileName);
        Assertions.assertEquals("micronaut", Files.readString(retrieved!));

        await this.service.deleteProfilePicture(USER_ID, fileName);
        Assertions.assertNull(await this.service.retrieveProfilePicture(USER_ID, fileName));
    }

    @Test
    async itUploadsAnInputStream(): Promise<void> {
        const path = this.picture();
        const key = await this.service.saveProfilePictureStream(USER_ID, Files.newInputStream(path), Files.size(path));
        Assertions.assertEquals(`${USER_ID}/profile.jpg`, key);

        const retrieved = await this.service.retrieveProfilePicture(USER_ID, "profile.jpg");
        Assertions.assertEquals("micronaut", Files.readString(retrieved!));
    }

    @Test
    async itListsEveryPage(): Promise<void> {
        const keys: string[] = [];
        for (let i = 0; i < 3; i++) {
            keys.push(await this.service.saveProfilePicture("pages", this.picture()));
        }

        // two pages, as a page has two keys
        const console = new LoggedMessages("example.ProfileService");
        try {
            await this.service.listProfilePicturesByPage("pages");
        } finally {
            console.close();
        }
        Assertions.assertEquals(keys.map(key => `Found: ${key}`).sort().join(), [...console.messages()].sort().join());
    }

    private picture(): Path {
        const path = Files.createTempFile("test-file", ".txt");
        return Files.writeString(path, "micronaut");
    }
}
