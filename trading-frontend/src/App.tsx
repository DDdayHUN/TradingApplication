import './App.css'
import {Route, Routes} from "react-router";
import PortfolioPage from "./pages/PortfolioPage.tsx";
import TraderPage from "./pages/TraderPage.tsx";
import StatisticsPage from "./pages/StatisticsPage.tsx";
import DashboardLayout from "./layouts/DashboardLayout.tsx";
import IbkrConnectionLayout from "./layouts/IbkrConnectionLayout.tsx";
import OrderPage from "./pages/OrderPage.tsx";
import ErrorPage from "./pages/error/ErrorPage.tsx";

export default function App() {
  return (
    <Routes>
        <Route path="/error" element={<ErrorPage/>}/>
        <Route element={<DashboardLayout/>}>
            <Route element={<IbkrConnectionLayout/>}>
                <Route path="/" element={<PortfolioPage />} />
                <Route path="/portfolio" element={<PortfolioPage />} />
                <Route path="/portfolio/traders" element={<TraderPage/>} />
                <Route path="/order/:orderId" element={<OrderPage />} />
                <Route path="/statistics" element={<StatisticsPage/>} />
            </Route>
        </Route>
    </Routes>
  );
}
