import { Outlet } from 'react-router-dom';
import Navbar from '../components/Navbar';
import Footer from '../components/Footer';
import MobileBottomNav from '../components/MobileBottomNav';
import BackendHealthBanner from '../components/BackendHealthBanner';

export default function MainLayout() {
  return (
    <div className="app-shell">
      <Navbar />
      <main className="app-main">
        <BackendHealthBanner />
        <Outlet />
      </main>
      <Footer />
      <MobileBottomNav />
    </div>
  );
}
