package in.tdb.meals.centre.contract;

import java.time.Instant;
import java.util.UUID;

public record CentreResponse(UUID id, String code, String name, Instant createdAt) {}
