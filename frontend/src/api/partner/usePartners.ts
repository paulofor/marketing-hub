import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import axios from "axios";

export interface PartnerInput {
  name: string;
  services: string;
  contact: string | null;
}
export interface Partner extends PartnerInput {
  id: number;
}
export interface PartnerTarget {
  scope: "PRODUCT_TYPE" | "PRODUCT";
  id: number;
}
export type PartnerRole =
  | "MANUFACTURING"
  | "DELIVERY"
  | "MANUFACTURING_AND_DELIVERY";
export interface EcosystemMember {
  partner: Partner;
  role: PartnerRole;
}

const directory = "/api/partners";
const ecosystemPath = ({ scope, id }: PartnerTarget) =>
  `${directory}/ecosystems/${scope}/${id}`;

export function usePartners() {
  return useQuery({
    queryKey: ["partners"],
    queryFn: async () => (await axios.get<Partner[]>(directory)).data,
  });
}

export function useSavePartner() {
  const cache = useQueryClient();
  return useMutation({
    mutationFn: async ({ id, data }: { id?: number; data: PartnerInput }) =>
      (id === undefined
        ? await axios.post<Partner>(directory, data)
        : await axios.put<Partner>(`${directory}/${id}`, data)
      ).data,
    onSettled: () =>
      Promise.all([
        cache.invalidateQueries({ queryKey: ["partners"] }),
        cache.invalidateQueries({ queryKey: ["partner-ecosystem"] }),
      ]),
  });
}

export function useEcosystem(target: PartnerTarget) {
  return useQuery({
    queryKey: ["partner-ecosystem", target.scope, target.id],
    queryFn: async () =>
      (await axios.get<EcosystemMember[]>(ecosystemPath(target))).data,
  });
}

export function useChangeMember(target: PartnerTarget) {
  const cache = useQueryClient();
  return useMutation({
    mutationFn: async ({
      partnerId,
      role,
    }: {
      partnerId: number;
      role: PartnerRole | null;
    }) => {
      const url = `${ecosystemPath(target)}/${partnerId}`;
      if (role === null) await axios.delete(url);
      else await axios.put(url, { role });
    },
    onSettled: () =>
      cache.invalidateQueries({
        queryKey: ["partner-ecosystem", target.scope, target.id],
      }),
  });
}

export function partnerError(error: unknown, fallback: string): string {
  const detail = axios.isAxiosError(error) && error.response?.data?.message;
  return typeof detail === "string" && detail.trim() ? detail : fallback;
}
