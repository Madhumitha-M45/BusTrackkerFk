package dto;

import java.util.List;

public class ETAResponse {

    private String statusBanner;             
    private String currentStop;
    private String nextStop;
    private String speed;
    private String distanceToNextStop;

    private String boardingStop;
    private String boardingEta;
    private String boardingArrival;

    private String destinationStop;
    private String destinationRemainingDistance;
    private String destinationEta;
    private String destinationArrival;

    private List<RouteStopDetailDTO> routeStops;
    private String lastUpdated;

    public ETAResponse() {}

    public String getStatusBanner() { return statusBanner; }
    public void setStatusBanner(String statusBanner) { this.statusBanner = statusBanner; }

    public String getCurrentStop() { return currentStop; }
    public void setCurrentStop(String currentStop) { this.currentStop = currentStop; }

    public String getNextStop() { return nextStop; }
    public void setNextStop(String nextStop) { this.nextStop = nextStop; }

    public String getSpeed() { return speed; }
    public void setSpeed(String speed) { this.speed = speed; }

    public String getDistanceToNextStop() { return distanceToNextStop; }
    public void setDistanceToNextStop(String distanceToNextStop) { this.distanceToNextStop = distanceToNextStop; }

    public String getBoardingStop() { return boardingStop; }
    public void setBoardingStop(String boardingStop) { this.boardingStop = boardingStop; }

    public String getBoardingEta() { return boardingEta; }
    public void setBoardingEta(String boardingEta) { this.boardingEta = boardingEta; }

    public String getBoardingArrival() { return boardingArrival; }
    public void setBoardingArrival(String boardingArrival) { this.boardingArrival = boardingArrival; }

    public String getDestinationStop() { return destinationStop; }
    public void setDestinationStop(String destinationStop) { this.destinationStop = destinationStop; }

    public String getDestinationRemainingDistance() { return destinationRemainingDistance; }
    public void setDestinationRemainingDistance(String destinationRemainingDistance) { this.destinationRemainingDistance = destinationRemainingDistance; }

    public String getDestinationEta() { return destinationEta; }
    public void setDestinationEta(String destinationEta) { this.destinationEta = destinationEta; }

    public String getDestinationArrival() { return destinationArrival; }
    public void setDestinationArrival(String destinationArrival) { this.destinationArrival = destinationArrival; }

    public List<RouteStopDetailDTO> getRouteStops() { return routeStops; }
    public void setRouteStops(List<RouteStopDetailDTO> routeStops) { this.routeStops = routeStops; }

    public String getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(String lastUpdated) { this.lastUpdated = lastUpdated; }
}