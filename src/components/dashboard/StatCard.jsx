import '../../styles/dashboard.css';

export default function StatCard({ label, value, note, icon: Icon }) {
  return (
    <article className="stat-card">
      <div className="stat-card__top">
        <span className="stat-card__label">{label}</span>
        {Icon && (
          <span className="stat-card__icon" aria-hidden="true">
            <Icon size={18} />
          </span>
        )}
      </div>
      <div className="stat-card__value">{value}</div>
      {note && <p className="stat-card__note">{note}</p>}
    </article>
  );
}
