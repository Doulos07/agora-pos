import { RouterProvider } from "react-router";
import { AppProviders } from "./app/providers/AppProviders";
import { router } from "./app/router/router";

const App = () => {
  return (
    <AppProviders>
      <RouterProvider router={router} />
    </AppProviders>
  );
};

export default App;
