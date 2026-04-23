import { Outlet } from "react-router-dom";
import AppSidebar from "@/components/layout/AppSidebar";

function AppLayout() {
  return (
    <div className="min-h-screen app-shell md:grid md:grid-cols-[290px_1fr]">
      <AppSidebar />
      <main className="p-4 md:p-8">
        <Outlet />
      </main>
    </div>
  );
}

export default AppLayout;
