import axios from "axios";
import { QueryClient, useQuery } from "@tanstack/react-query";
export const api = axios.create({
  baseURL: "/api",
  headers: { "X-MutationTruth": "1" },
});
export const client = new QueryClient({
  defaultOptions: { queries: { retry: false, staleTime: 5000 } },
});
export function data<T = any>(url: string, enable = true, interval?: number) {
  return useQuery<T>({
    queryKey: [url],
    queryFn: async () => (await api.get(url)).data,
    enabled: enable,
    refetchInterval: interval,
  });
}
export const labels: Record<string, string> = {
  grade: "Student Grade Calculator",
  bank: "Banking Simulation",
  calculator: "Basic Calculator",
  shop: "E-Commerce Discount",
  inventory: "Medical Store Inventory",
  course: "Course Registration",
  approved: "Approved development project",
};
export type Config = {
  projectId: number;
  seed: number;
  mode: string;
  repetitions: number;
  minimum: number;
  timeout: number;
  budget: number;
  operators: string[];
  probability: number;
  testClass: string;
  keys: string[];
  replayOf?: number;
};
export const defaults: Config = {
  projectId: 0,
  seed: 33,
  mode: "stable",
  repetitions: 10,
  minimum: 5,
  timeout: 10,
  budget: 1,
  operators: ["DEFAULTS"],
  probability: 20,
  testClass: "",
  keys: [],
};
export type Project = {
  id: number;
  name: string;
  sample: string;
  archived: boolean;
  settings: Config | null;
};
export type Run = {
  id: number;
  project_id: number;
  config: Config;
  state: string;
  stage: string;
  created: string;
  ended?: string;
  name: string;
  sample: string;
  completed: number;
  planned: number;
  pit_score?: number;
  build_ms: number;
  coverage: any;
  summary: any;
};
export type Mutant = {
  id: number;
  key: string;
  mutatedClass: string;
  mutatedMethod: string;
  mutator: string;
  line: number;
  status: string;
  originalCode: string;
  mutantCode: string;
  originalHash: string;
  mutantHash: string;
  source: string;
  description: string;
  test: string;
  killingTest: string;
  indexes: number[];
  methodDescription: string;
  analysis: any;
};
export type Detail = Run & {
  mutants: Mutant[];
  pairs: any[];
  tests: any[];
  logs: any[];
  clusters: any[];
};
export const pct = (v?: number | null) =>
  v == null ? "N/A" : Number(v.toFixed(2)) + "%";
export const short = (s: string) => s.split(".").pop() || s;
export const pretty = (s: string) => s.toLowerCase().replaceAll("_", " ");
export function notify(message: string) {
  window.dispatchEvent(new CustomEvent("notice", { detail: message }));
}
export function error(e: unknown) {
  notify(
    axios.isAxiosError(e)
      ? e.response?.data?.message ||
          "Request failed. Check service availability."
      : "Operation failed",
  );
}
export const refresh = () => client.invalidateQueries();
