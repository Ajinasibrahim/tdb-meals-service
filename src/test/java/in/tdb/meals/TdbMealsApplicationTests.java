package in.tdb.meals;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class TdbMealsApplicationTests {

    @Test
    void contextLoads_defaultTestProfile_startsSuccessfully() {}
}
