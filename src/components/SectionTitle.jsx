import '../styles/components.css';

export default function SectionTitle({
  eyebrow,
  title,
  subtitle,
  align = 'left',
  action = null,
}) {
  const isCentered = align === 'center';

  return (
    <div className={`section-title ${isCentered ? 'section-title--center' : ''}`}>
      <div>
        {eyebrow && <span className="section-title__eyebrow">{eyebrow}</span>}
        <h2 className="section-title__heading">{title}</h2>
        {subtitle && <p className="section-title__subtitle">{subtitle}</p>}
      </div>
      {action && <div className="section-title__action">{action}</div>}
    </div>
  );
}
