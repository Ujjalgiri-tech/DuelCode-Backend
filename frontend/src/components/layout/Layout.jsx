import { useState } from "react";
import { Sidebar } from "./Sidebar";
import { TopNav } from "./TopNav";

export function Layout({ children, sidebar = true }) {
  const [mobile, setMobile] = useState(false);

  return (
    <div className="app">
      {sidebar ? <Sidebar mobile={mobile} onClose={() => setMobile(false)} /> : null}
      {mobile && <button className="scrim" onClick={() => setMobile(false)} aria-label="Close navigation" />}
      <section className="app-main">
        <TopNav onOpenMobile={() => setMobile(true)} />
        <main className="page">{children}</main>
      </section>
    </div>
  );
}

export default Layout;
