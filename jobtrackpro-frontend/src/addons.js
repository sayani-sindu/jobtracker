// Optional local experiments. If src/local/addon.jsx exists (the folder is git-ignored),
// it is used during `npm run dev`. Without it, and in production builds, all of this does nothing.
const addon = import.meta.env.DEV
  ? Object.values(import.meta.glob("./local/addon.jsx", { eager: true, import: "default" }))[0] ?? {}
  : {};

const Nothing = () => null;

/** Tell the local add-on that something happened, for example notifyAddon("onLogin", user). */
export const notifyAddon = (event, data) => addon[event]?.(data);

export const DashboardTop = addon.DashboardTop ?? Nothing;
export const DashboardBottom = addon.DashboardBottom ?? Nothing;
