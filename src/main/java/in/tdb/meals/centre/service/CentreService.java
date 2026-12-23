package in.tdb.meals.centre.service;

import in.tdb.meals.centre.contract.CentreResponse;
import in.tdb.meals.centre.contract.CreateCentreRequest;
import in.tdb.meals.centre.model.Centre;
import in.tdb.meals.centre.repository.CentreRepository;
import in.tdb.meals.exception.ApiException;
import in.tdb.meals.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CentreService {

    private final CentreRepository centreRepository;
    private final Clock appClock;

    @Transactional
    public CentreResponse createCentre(CreateCentreRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();
        if (centreRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ApiException(
                    ErrorCode.DUPLICATE_RESOURCE,
                    "A centre with this code already exists",
                    Map.of("code", normalizedCode));
        }
        Centre centre = Centre.create(normalizedCode, request.name(), appClock.instant());
        try {
            centre = centreRepository.saveAndFlush(centre);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(
                    ErrorCode.DUPLICATE_RESOURCE,
                    "A centre with this code already exists",
                    Map.of("code", normalizedCode));
        }
        return toResponse(centre);
    }

    @Transactional(readOnly = true)
    public List<CentreResponse> listCentres() {
        return centreRepository.findAllByOrderByNameAscIdAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Centre getCentreEntity(UUID centreId) {
        return centreRepository
                .findById(centreId)
                .orElseThrow(
                        () ->
                                new ApiException(
                                        ErrorCode.RESOURCE_NOT_FOUND,
                                        "Centre not found",
                                        Map.of("centreId", centreId)));
    }

    private CentreResponse toResponse(Centre centre) {
        return new CentreResponse(
                centre.getId(), centre.getCode(), centre.getName(), centre.getCreatedAt());
    }
}
