import '../styles/RiderView.css';

export function RideStatus({ trip, onCancel, onComplete }) {
  if (!trip) return null;

  const statusLabel = {
    REQUESTED:   '⏳ Requested',
    MATCHED:     '🔗 Driver Matched',
    ACCEPTED:    '👋 Driver Accepted',
    IN_PROGRESS: '🚗 In Progress',
    COMPLETED:   '✓  Completed',
    CANCELLED:   '✕  Cancelled',
  }[trip.status] ?? trip.status;

  return (
    <div className="ride-status">
      {/* Status badge */}
      <div className={`status-badge status-${trip.status.toLowerCase()}`}>
        {statusLabel}
      </div>

      {/* Trip Details */}
      <div className="trip-details">
        <div className="detail-row">
          <span className="label">Trip ID</span>
          <span className="value">#{trip.id}</span>
        </div>
        <div className="detail-row">
          <span className="label">Distance</span>
          <span className="value">{trip.distanceKm?.toFixed(2)} km</span>
        </div>
        <div className="detail-row">
          <span className="label">Est. Fare</span>
          <span className="value">₹{trip.estimatedFare}</span>
        </div>
        {trip.finalFare && (
          <div className="detail-row">
            <span className="label">Final Fare</span>
            <span className="value final-fare">₹{trip.finalFare}</span>
          </div>
        )}
      </div>

      {/* Driver Info */}
      {trip.driverId && (
        <div className="driver-info">
          <div className="driver-info-header">🚗 Your Driver</div>
          <div className="detail-row">
            <span className="label">Name</span>
            <span className="value">{trip.driverName || 'Unknown'}</span>
          </div>
          <div className="detail-row">
            <span className="label">Phone</span>
            <span className="value">{trip.driverPhone || '—'}</span>
          </div>
          <div className="detail-row">
            <span className="label">Rating</span>
            <span className="value">
              {trip.driverRating ? `${trip.driverRating} ⭐` : '—'}
            </span>
          </div>
        </div>
      )}

      <div className="action-buttons">
        {['REQUESTED', 'MATCHED', 'ACCEPTED'].includes(trip.status) && (
          <button className="btn btn-danger" onClick={onCancel}>
            Cancel Ride
          </button>
        )}
        {trip.status === 'IN_PROGRESS' && (
          <button className="btn btn-success" onClick={onComplete}>
            Mark as Arrived
          </button>
        )}
      </div>
    </div>
  );
}
