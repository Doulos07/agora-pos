import { RouterProvider } from "react-router";
import { AppErrorBoundary } from "@/shared/components/AppErrorBoundary";
import { OfflineBanner } from "@/shared/components/OfflineBanner";
import { AppProviders } from "./app/providers/AppProviders";
import { router } from "./app/router/router";

const App = () => {
  return (
    <AppErrorBoundary>
      <AppProviders>
        <OfflineBanner />
        <RouterProvider router={router} />
      </AppProviders>
    </AppErrorBoundary>
  );
};

export default App;
