import { Link } from 'react-router-dom';
import { ArrowRight, CalendarPlus, Compass, LayoutDashboard } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import heroStadiumImg from '../assets/hero-stadium.jpg';

const HERO_HIGHLIGHTS = [
  { value: 'Players & Captains', label: 'Find squads & matchday roles' },
  { value: 'Clubs & Leagues', label: 'Manage rosters & fixtures' },
  { value: 'Live Scoring', label: 'Ball-by-ball stats & NRR' },
];

export default function Hero() {
  const { isAuthenticated } = useAuth();

  return (
    <section className="hero" id="top">
      <div className="hero__media" aria-hidden="true">
        <img
          src={heroStadiumImg}
          alt=""
          className="hero__bg-image"
        />
        <div className="hero__overlay" />
      </div>

      <div className="container">
        <div className="hero__content">
          <span className="hero__pill">
            Grassroots &amp; Club Cricket Platform
          </span>

          <h1 className="hero__title">
            Your Cricket.{' '}
            <span className="hero__title-highlight">Your Community.</span>
          </h1>

          <p className="hero__subtitle">
            Discover local clubs, manage Playing XIs, score matches ball-by-ball in real time,
            and track verified career statistics and tournament standings.
          </p>

          <div className="hero__actions">
            <Link to="/matches/create" className="btn btn-primary btn-lg">
              <CalendarPlus size={18} />
              Create Match
            </Link>
            <Link to="/teams" className="btn btn-secondary btn-lg">
              <Compass size={18} />
              Explore Teams
            </Link>
            {isAuthenticated ? (
              <Link to="/dashboard" className="btn btn-secondary btn-lg">
                <LayoutDashboard size={18} />
                Open Dashboard
              </Link>
            ) : (
              <Link to="/register" className="btn btn-secondary btn-lg">
                Get Started
                <ArrowRight size={18} />
              </Link>
            )}
          </div>

          <div className="hero__highlights">
            {HERO_HIGHLIGHTS.map((item) => (
              <div key={item.value} className="hero__highlight-item">
                <span className="hero__highlight-value">{item.value}</span>
                <span className="hero__highlight-label">{item.label}</span>
              </div>
            ))}
          </div>
        </div>
      </div>
    </section>
  );
}
