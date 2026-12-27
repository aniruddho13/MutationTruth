import { it, expect } from "vitest";
import { render, fireEvent } from "@testing-library/react";
import { Example, loginSchema } from "./Public";
import { Metrics } from "./Workspace";
import { filterMutants } from "./Evidence";
import { pct, type Mutant } from "./data";
it("the boundary separates the two versions only at 40", () => {
  const dom = render(<Example />);
  expect(dom.getByText("false")).toBeTruthy();
  fireEvent.click(dom.getByText("41"));
  expect(dom.getAllByText("true")).toHaveLength(2);
});
it("reports zero separately from an undefined percentage", () => {
  expect(pct(0)).toBe("0%");
  const view = render(<Metrics items={{ rate: null }} />);
  expect(view.getByText("N/A")).toBeTruthy();
});
it("rejects weak passwords", () => {
  expect(
    loginSchema.safeParse({ username: "name", password: "abc" }).success,
  ).toBe(false);
});
it("combines search and outcome filters", () => {
  const rows = [
    { mutatedClass: "TestClass", status: "KILLED" },
    { mutatedClass: "TestClass", status: "SURVIVED" },
  ] as Mutant[];
  expect(filterMutants(rows, "test", "KILLED")).toEqual([rows[0]]);
  expect(filterMutants(rows, "xyz", "")).toHaveLength(0);
});
