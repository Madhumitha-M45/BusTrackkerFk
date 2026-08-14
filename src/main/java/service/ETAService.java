package service;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import dto.ETARequest;
import dto.ETAResponse;
import dto.RouteStopDetailDTO;

import model.BusLocation;
import model.Route;
import model.RouteStop;
import model.Stop;

import repository.BusLocationRepository;
import repository.RouteRepository;
import repository.RouteStopRepository;
import repository.StopRepository;

public class ETAService {

    private final StopRepository stopRepository;
    private final RouteRepository routeRepository;
    private final RouteStopRepository routeStopRepository;
    private final BusLocationRepository busLocationRepository;

    public ETAService() {

        this.stopRepository = new StopRepository();
        this.routeRepository = new RouteRepository();
        this.routeStopRepository = new RouteStopRepository();
        this.busLocationRepository = new BusLocationRepository();
    }

    // =========================================================
    // SEARCH STOPS
    // =========================================================

    public List<String> searchStops(String query) {

        if (query == null || query.trim().isEmpty()) {
            return new ArrayList<>();
        }

        String searchText = query.trim().toLowerCase();

        return stopRepository
                .getAllStops()
                .stream()
                .map(Stop::getStopName)
                .filter(name -> name != null)
                .filter(name ->
                        name.toLowerCase().contains(searchText)
                )
                .distinct()
                .collect(Collectors.toList());
    }

    // =========================================================
    // SEARCH BUS
    // =========================================================

    public List<ETAResponse> searchBus(ETARequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Request cannot be null"
            );
        }

        if (request.getBoardingStop() == null ||
                request.getBoardingStop().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Boarding stop is required"
            );
        }

        if (request.getDestinationStop() == null ||
                request.getDestinationStop().trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "Destination stop is required"
            );
        }

        return calculateETAForAllBuses(request);
    }

    // =========================================================
    // CALCULATE ETA FOR ONE BUS
    // =========================================================

    public ETAResponse calculateETA(ETARequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Request cannot be null"
            );
        }

        Stop boardingStop =
                findStopByName(request.getBoardingStop());

        Stop destinationStop =
                findStopByName(request.getDestinationStop());

        if (boardingStop == null ||
                destinationStop == null) {

            throw new IllegalArgumentException(
                    "Boarding or Destination stop not found in system."
            );
        }

        Route route =
                findMatchingRoute(
                        boardingStop.getStopId(),
                        destinationStop.getStopId()
                );

        if (route == null) {

            throw new IllegalStateException(
                    "No route connects "
                            + request.getBoardingStop()
                            + " to "
                            + request.getDestinationStop()
            );
        }

        List<RouteStop> routeStops =
                routeStopRepository.getRouteStopsByRouteId(
                        route.getRouteId()
                );

        routeStops.sort(
                Comparator.comparingInt(
                        RouteStop::getStopOrder
                )
        );

        RouteStop boardingRouteStop =
                findRouteStop(
                        routeStops,
                        boardingStop.getStopId()
                );

        RouteStop destinationRouteStop =
                findRouteStop(
                        routeStops,
                        destinationStop.getStopId()
                );

        if (boardingRouteStop == null ||
                destinationRouteStop == null) {

            throw new IllegalStateException(
                    "Boarding or destination stop is not part of the route."
            );
        }

        List<BusLocation> validBuses =
                busLocationRepository
                        .getAllBusLocations()
                        .stream()
                        .filter(loc ->
                                loc != null &&
                                loc.getRouteId() != null &&
                                route.getRouteId()
                                        .equalsIgnoreCase(
                                                loc.getRouteId()
                                        )
                        )
                        .filter(loc ->
                                isBusActive(loc.getStatus())
                        )
                        .filter(loc ->
                                !hasBusPassedStop(
                                        routeStops,
                                        loc,
                                        boardingRouteStop.getStopOrder()
                                )
                        )
                        .collect(Collectors.toList());

        BusLocation selectedBus =
                validBuses
                        .stream()
                        .min(
                                Comparator.comparingDouble(
                                        bus ->
                                                calculateSegmentDistanceToStop(
                                                        routeStops,
                                                        bus,
                                                        boardingRouteStop
                                                                .getStopOrder()
                                                )
                                )
                        )
                        .orElse(null);

        return buildETAResponse(
                request,
                route,
                routeStops,
                boardingRouteStop,
                destinationRouteStop,
                selectedBus
        );
    }

    // =========================================================
    // CALCULATE ETA FOR ALL BUSES
    // =========================================================

    public List<ETAResponse> calculateETAForAllBuses(
            ETARequest request) {

        List<ETAResponse> responses =
                new ArrayList<>();

        if (request == null) {
            return responses;
        }

        Stop boardingStop =
                findStopByName(
                        request.getBoardingStop()
                );

        Stop destinationStop =
                findStopByName(
                        request.getDestinationStop()
                );

        if (boardingStop == null ||
                destinationStop == null) {

            return responses;
        }

        Route route =
                findMatchingRoute(
                        boardingStop.getStopId(),
                        destinationStop.getStopId()
                );

        if (route == null) {
            return responses;
        }

        List<RouteStop> routeStops =
                routeStopRepository.getRouteStopsByRouteId(
                        route.getRouteId()
                );

        routeStops.sort(
                Comparator.comparingInt(
                        RouteStop::getStopOrder
                )
        );

        RouteStop boardingRouteStop =
                findRouteStop(
                        routeStops,
                        boardingStop.getStopId()
                );

        RouteStop destinationRouteStop =
                findRouteStop(
                        routeStops,
                        destinationStop.getStopId()
                );

        if (boardingRouteStop == null ||
                destinationRouteStop == null) {

            return responses;
        }

        List<BusLocation> validBuses =
                busLocationRepository
                        .getAllBusLocations()
                        .stream()
                        .filter(loc ->
                                loc != null &&
                                loc.getRouteId() != null &&
                                route.getRouteId()
                                        .equalsIgnoreCase(
                                                loc.getRouteId()
                                        )
                        )
                        .filter(loc ->
                                isBusActive(loc.getStatus())
                        )
                        .filter(loc ->
                                !hasBusPassedStop(
                                        routeStops,
                                        loc,
                                        boardingRouteStop.getStopOrder()
                                )
                        )
                        .collect(Collectors.toList());

        for (BusLocation bus : validBuses) {

            responses.add(
                    buildETAResponse(
                            request,
                            route,
                            routeStops,
                            boardingRouteStop,
                            destinationRouteStop,
                            bus
                    )
            );
        }

        return responses;
    }

    // =========================================================
    // BUILD ETA RESPONSE
    // =========================================================

    private ETAResponse buildETAResponse(
            ETARequest request,
            Route route,
            List<RouteStop> routeStops,
            RouteStop boardingRouteStop,
            RouteStop destinationRouteStop,
            BusLocation busLocation) {

        ETAResponse response =
                new ETAResponse();

        // =====================================================
        // TIMESTAMP
        // =====================================================

        String timestamp;

        if (busLocation != null &&
                busLocation.getLastUpdated() != null &&
                !busLocation.getLastUpdated().trim().isEmpty()) {

            timestamp =
                    busLocation.getLastUpdated();

        } else if (request.getTravelTime() != null &&
                !request.getTravelTime().trim().isEmpty()) {

            timestamp =
                    request.getTravelTime();

        } else {

            timestamp =
                    LocalTime.now()
                            .format(
                                    DateTimeFormatter.ofPattern(
                                            "HH:mm:ss"
                                    )
                            );
        }

        // =====================================================
        // BUS EXISTS
        // =====================================================

        if (busLocation != null) {

            double speed =
                    busLocation.getSpeed();

            // -------------------------------------------------
            // BUS ID
            // -------------------------------------------------

            response.setBusId(
                    busLocation.getBusId()
            );

            // -------------------------------------------------
            // BUS NUMBER
            // -------------------------------------------------
            //
            // BusLocation does not contain busNumber.
            // Leave null until BusRepository is connected.
            //
            // -------------------------------------------------

            response.setBusNumber(null);

            // -------------------------------------------------
            // STATUS
            // -------------------------------------------------

            response.setStatus(
                    busLocation.getStatus()
            );

            // -------------------------------------------------
            // STATUS BANNER
            // -------------------------------------------------

            if ("WAITING".equalsIgnoreCase(
                    busLocation.getStatus())
                    ||
                    "AT_STOP".equalsIgnoreCase(
                            busLocation.getStatus())) {

                response.setStatusBanner(
                        "Bus is waiting at "
                                + busLocation.getCurrentStopName()
                );

            } else {

                response.setStatusBanner(
                        "Bus is running towards "
                                + busLocation.getNextStopName()
                );
            }

            // -------------------------------------------------
            // CURRENT STOP
            // -------------------------------------------------

            response.setCurrentStop(
                    busLocation.getCurrentStopName()
            );

            // -------------------------------------------------
            // NEXT STOP
            // -------------------------------------------------

            response.setNextStop(
                    busLocation.getNextStopName()
            );

            // -------------------------------------------------
            // SPEED
            // -------------------------------------------------

            response.setSpeed(
                    ETACalculator.roundDistance(speed)
            );

            // -------------------------------------------------
            // DISTANCE TO NEXT STOP
            // -------------------------------------------------

            response.setDistanceToNextStop(
                    ETACalculator.roundDistance(
                            busLocation.getDistanceRemaining()
                    )
            );

            // =================================================
            // DISTANCE TO BOARDING STOP
            // =================================================

            double distToBoarding =
                    calculateSegmentDistanceToStop(
                            routeStops,
                            busLocation,
                            boardingRouteStop.getStopOrder()
                    );

            // =================================================
            // DISTANCE TO DESTINATION
            // =================================================

            double distToDestination =
                    calculateSegmentDistanceToStop(
                            routeStops,
                            busLocation,
                            destinationRouteStop.getStopOrder()
                    );

            distToBoarding =
                    ETACalculator.roundDistance(
                            distToBoarding
                    );

            distToDestination =
                    ETACalculator.roundDistance(
                            distToDestination
                    );

            // =================================================
            // ETA TO BOARDING
            // =================================================

            long boardingEtaMins =
                    ETACalculator.calculateETAMinutes(
                            distToBoarding,
                            speed
                    );

            // =================================================
            // ETA TO DESTINATION
            // =================================================

            long destinationEtaMins =
                    ETACalculator.calculateETAMinutes(
                            distToDestination,
                            speed
                    );

            // =================================================
            // BOARDING
            // =================================================

            response.setBoardingStop(
                    boardingRouteStop.getStopName()
            );

            response.setRemainingDistanceToBoardingStop(
                    distToBoarding
            );

            response.setBoardingEta(
                    ETACalculator.formatETAString(
                            boardingEtaMins
                    )
            );

            response.setBoardingArrival(
                    ETACalculator.calculateArrivalTime(
                            timestamp,
                            boardingEtaMins
                    )
            );

            // =================================================
            // DESTINATION
            // =================================================

            response.setDestinationStop(
                    destinationRouteStop.getStopName()
            );

            response.setDestinationRemainingDistance(
                    distToDestination
            );

            response.setDestinationEta(
                    ETACalculator.formatETAString(
                            destinationEtaMins
                    )
            );

            response.setDestinationArrival(
                    ETACalculator.calculateArrivalTime(
                            timestamp,
                            destinationEtaMins
                    )
            );

            // =================================================
            // STARTING FROM
            // =================================================

            response.setStartingFrom(
                    route.getSource()
            );

            // =================================================
            // DEPARTURE TIME
            // =================================================
            //
            // Route does not contain departureTime.
            // Therefore we cannot populate the real value yet.
            //
            // =================================================

            response.setDepartureTime(
                    "N/A"
            );

            // =================================================
            // LATITUDE / LONGITUDE
            // =================================================
            //
            // BusLocation does not currently contain these fields.
            //
            // =================================================

            response.setLatitude(0.0);
            response.setLongitude(0.0);

            // =================================================
            // LAST UPDATED
            // =================================================

            response.setLastUpdated(
                    ETACalculator.format12HourTime(
                            timestamp
                    )
            );

            // =================================================
            // ROUTE TIMELINE
            // =================================================

            response.setRouteStops(
                    buildTimeline(
                            routeStops,
                            busLocation,
                            speed
                    )
            );

        } else {

            // =================================================
            // NO ACTIVE BUS
            // =================================================

            response.setBusId(null);
            response.setBusNumber(null);

            response.setStatus(
                    "NO_BUS"
            );

            response.setStatusBanner(
                    "No active bus available on this route"
            );

            response.setSpeed(0.0);

            response.setCurrentStop("N/A");
            response.setNextStop("N/A");

            response.setDistanceToNextStop(0.0);

            response.setBoardingStop(
                    boardingRouteStop.getStopName()
            );

            response.setRemainingDistanceToBoardingStop(
                    0.0
            );

            response.setBoardingEta(
                    "No live bus"
            );

            response.setBoardingArrival(
                    "N/A"
            );

            response.setDestinationStop(
                    destinationRouteStop.getStopName()
            );

            response.setDestinationRemainingDistance(
                    0.0
            );

            response.setDestinationEta(
                    "N/A"
            );

            response.setDestinationArrival(
                    "N/A"
            );

            response.setStartingFrom(
                    route.getSource()
            );

            response.setDepartureTime(
                    "N/A"
            );

            response.setLatitude(0.0);
            response.setLongitude(0.0);

            response.setLastUpdated(
                    ETACalculator.format12HourTime(
                            timestamp
                    )
            );

            response.setRouteStops(
                    buildEmptyTimeline(
                            routeStops
                    )
            );
        }

        return response;
    }

    // =========================================================
    // CALCULATE SEGMENT DISTANCE
    // =========================================================

    private double calculateSegmentDistanceToStop(
            List<RouteStop> routeStops,
            BusLocation busLocation,
            int targetStopOrder) {

        if (busLocation == null) {
            return 0.0;
        }

        RouteStop currentStop =
                findRouteStop(
                        routeStops,
                        busLocation.getCurrentStopId()
                );

        RouteStop nextStop =
                findRouteStop(
                        routeStops,
                        busLocation.getNextStopId()
                );

        int currentOrder =
                currentStop != null
                        ? currentStop.getStopOrder()
                        : 0;

        int nextOrder =
                nextStop != null
                        ? nextStop.getStopOrder()
                        : currentOrder + 1;

        if (targetStopOrder <= currentOrder) {
            return 0.0;
        }

        double totalDistance =
                Math.max(
                        0.0,
                        busLocation.getDistanceRemaining()
                );

        if (targetStopOrder == nextOrder) {
            return totalDistance;
        }

        for (RouteStop routeStop : routeStops) {

            if (routeStop.getStopOrder() > nextOrder
                    &&
                    routeStop.getStopOrder()
                            <= targetStopOrder) {

                totalDistance +=
                        Math.max(
                                0.0,
                                routeStop.getDistanceFromPrevious()
                        );
            }
        }

        return totalDistance;
    }

    // =========================================================
    // CHECK WHETHER BUS PASSED STOP
    // =========================================================

    private boolean hasBusPassedStop(
            List<RouteStop> routeStops,
            BusLocation busLocation,
            int targetStopOrder) {

        if (busLocation == null) {
            return false;
        }

        RouteStop currentStop =
                findRouteStop(
                        routeStops,
                        busLocation.getCurrentStopId()
                );

        if (currentStop == null) {
            return false;
        }

        return currentStop.getStopOrder()
                > targetStopOrder;
    }

    // =========================================================
    // BUILD ROUTE TIMELINE
    // =========================================================

    private List<RouteStopDetailDTO> buildTimeline(
            List<RouteStop> routeStops,
            BusLocation busLocation,
            double speed) {

        List<RouteStopDetailDTO> timeline =
                new ArrayList<>();

        RouteStop busCurrentStop =
                findRouteStop(
                        routeStops,
                        busLocation.getCurrentStopId()
                );

        int currentOrder =
                busCurrentStop != null
                        ? busCurrentStop.getStopOrder()
                        : 0;

        for (RouteStop routeStop : routeStops) {

            RouteStopDetailDTO item =
                    new RouteStopDetailDTO();

            item.setStopId(
                    routeStop.getStopId()
            );

            item.setStopName(
                    routeStop.getStopName()
            );

            item.setStopOrder(
                    routeStop.getStopOrder()
            );

            boolean isCurrentStop =
                    routeStop.getStopId() != null
                            &&
                    busLocation.getCurrentStopId() != null
                            &&
                    routeStop.getStopId()
                            .equalsIgnoreCase(
                                    busLocation.getCurrentStopId()
                            );

            if (isCurrentStop) {

                item.setCurrentStop(true);

                item.setExpectedArrivalText(
                        "Bus is here"
                );

                item.setDistanceAwayText("");

            } else if (
                    routeStop.getStopOrder()
                            < currentOrder) {

                item.setCurrentStop(false);

                item.setExpectedArrivalText(
                        "Passed"
                );

                item.setDistanceAwayText("");

            } else {

                item.setCurrentStop(false);

                double distanceFromBus =
                        calculateSegmentDistanceToStop(
                                routeStops,
                                busLocation,
                                routeStop.getStopOrder()
                        );

                long etaMinutes =
                        ETACalculator.calculateETAMinutes(
                                distanceFromBus,
                                speed
                        );

                item.setExpectedArrivalText(
                        ETACalculator.formatETAString(
                                etaMinutes
                        )
                );

                item.setDistanceAwayText(
                        ETACalculator.roundDistance(
                                distanceFromBus
                        ) + " km away"
                );
            }

            timeline.add(item);
        }

        return timeline;
    }

    // =========================================================
    // EMPTY ROUTE TIMELINE
    // =========================================================

    private List<RouteStopDetailDTO> buildEmptyTimeline(
            List<RouteStop> routeStops) {

        List<RouteStopDetailDTO> timeline =
                new ArrayList<>();

        for (RouteStop routeStop : routeStops) {

            RouteStopDetailDTO item =
                    new RouteStopDetailDTO();

            item.setStopId(
                    routeStop.getStopId()
            );

            item.setStopName(
                    routeStop.getStopName()
            );

            item.setStopOrder(
                    routeStop.getStopOrder()
            );

            item.setCurrentStop(false);

            item.setExpectedArrivalText(
                    "N/A"
            );

            item.setDistanceAwayText(
                    ETACalculator.roundDistance(
                            routeStop.getDistanceFromPrevious()
                    ) + " km away"
            );

            timeline.add(item);
        }

        return timeline;
    }

    // =========================================================
    // FIND STOP BY NAME
    // =========================================================

    private Stop findStopByName(String stopName) {

        if (stopName == null ||
                stopName.trim().isEmpty()) {

            return null;
        }

        return stopRepository
                .getAllStops()
                .stream()
                .filter(stop ->
                        stop != null &&
                        stop.getStopName() != null
                )
                .filter(stop ->
                        stopName.trim()
                                .equalsIgnoreCase(
                                        stop.getStopName().trim()
                                )
                )
                .findFirst()
                .orElse(null);
    }

    // =========================================================
    // FIND MATCHING ROUTE
    // =========================================================

    private Route findMatchingRoute(
            String boardingStopId,
            String destinationStopId) {

        if (boardingStopId == null ||
                destinationStopId == null) {

            return null;
        }

        for (Route route :
                routeRepository.getAllRoutes()) {

            if (route == null ||
                    route.getRouteId() == null) {

                continue;
            }

            List<RouteStop> stops =
                    routeStopRepository
                            .getRouteStopsByRouteId(
                                    route.getRouteId()
                            );

            RouteStop boardingStop =
                    findRouteStop(
                            stops,
                            boardingStopId
                    );

            RouteStop destinationStop =
                    findRouteStop(
                            stops,
                            destinationStopId
                    );

            if (boardingStop != null &&
                    destinationStop != null &&
                    boardingStop.getStopOrder()
                            <
                    destinationStop.getStopOrder()) {

                return route;
            }
        }

        return null;
    }

    // =========================================================
    // FIND ROUTE STOP
    // =========================================================

    private RouteStop findRouteStop(
            List<RouteStop> stops,
            String stopId) {

        if (stops == null ||
                stopId == null) {

            return null;
        }

        return stops
                .stream()
                .filter(stop ->
                        stop != null &&
                        stop.getStopId() != null
                )
                .filter(stop ->
                        stopId.equalsIgnoreCase(
                                stop.getStopId()
                        )
                )
                .findFirst()
                .orElse(null);
    }

    // =========================================================
    // CHECK ACTIVE BUS
    // =========================================================

    private boolean isBusActive(String status) {

        if (status == null) {
            return false;
        }

        String value =
                status.trim().toUpperCase();

        return "RUNNING".equals(value)
                ||
                "WAITING".equals(value)
                ||
                "AT_STOP".equals(value)
                ||
                "ACTIVE".equals(value);
    }
}