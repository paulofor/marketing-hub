import { FormEvent, useState } from "react";
import {
  Partner,
  PartnerRole,
  PartnerTarget,
  partnerError,
  useChangeMember,
  useEcosystem,
} from "../../api/partner/usePartners";

const roles: Record<PartnerRole, string> = {
  MANUFACTURING: "Fabricação",
  DELIVERY: "Entrega",
  MANUFACTURING_AND_DELIVERY: "Fabricação e entrega",
};

export default function PartnerEcosystem({
  target,
  partners,
}: {
  target: PartnerTarget;
  partners: Partner[];
}) {
  const members = useEcosystem(target);
  const change = useChangeMember(target);
  const [partnerId, setPartnerId] = useState("");
  const [role, setRole] = useState<PartnerRole | "">("");
  const [notice, setNotice] = useState("");

  function selectPartner(value: string) {
    setPartnerId(value);
    setRole(
      members.data?.find((member) => member.partner.id === Number(value))
        ?.role ?? "",
    );
    setNotice("");
    change.reset();
  }

  function save(event: FormEvent) {
    event.preventDefault();
    if (!partnerId || !role) return;
    setNotice("");
    change.mutate(
      { partnerId: Number(partnerId), role },
      {
        onSuccess: () => {
          setPartnerId("");
          setRole("");
          setNotice("Responsabilidade salva.");
        },
      },
    );
  }

  function detach(id: number) {
    setNotice("");
    change.mutate(
      { partnerId: id, role: null },
      {
        onSuccess: () => {
          if (partnerId === String(id)) {
            setPartnerId("");
            setRole("");
          }
          setNotice("Vínculo removido deste ecossistema.");
        },
      },
    );
  }

  if (members.isLoading) return <p role="status">Carregando ecossistema…</p>;
  if (members.isError)
    return (
      <p className="alert alert-danger" role="alert">
        {partnerError(
          members.error,
          "Não foi possível carregar este ecossistema.",
        )}
      </p>
    );

  return (
    <div>
      {members.data?.length === 0 && (
        <p>Nenhum parceiro vinculado a este ecossistema.</p>
      )}
      <ul className="list-group mb-3">
        {members.data?.map(({ partner, role: assigned }) => (
          <li
            key={partner.id}
            className="list-group-item d-flex flex-wrap gap-2 align-items-center justify-content-between"
          >
            <div className="text-break">
              <strong>{partner.name}</strong>
              <span className="d-block">{roles[assigned]}</span>
            </div>
            <button
              type="button"
              className="btn btn-outline-secondary btn-sm"
              disabled={change.isPending}
              aria-label={`Desvincular ${partner.name}`}
              onClick={() => detach(partner.id)}
            >
              {change.isPending &&
                change.variables?.role === null &&
                change.variables.partnerId === partner.id && (
                  <span
                    className="spinner-border spinner-border-sm me-1"
                    aria-hidden="true"
                  />
                )}
              Desvincular
            </button>
          </li>
        ))}
      </ul>
      {notice && (
        <p role="status" className="text-success">
          {notice}
        </p>
      )}
      {change.isError && (
        <p role="alert" className="alert alert-danger">
          {partnerError(
            change.error,
            "Não foi possível confirmar a alteração. Consulte o ecossistema ou tente novamente.",
          )}
        </p>
      )}
      {partners.length > 0 && (
        <form onSubmit={save}>
          <fieldset
            disabled={change.isPending}
            className="row g-2 align-items-end"
          >
            <div className="col-md-5">
              <label htmlFor="ecosystem-partner" className="form-label">
                Parceiro *
              </label>
              <select
                id="ecosystem-partner"
                className="form-select"
                required
                value={partnerId}
                onChange={(e) => selectPartner(e.target.value)}
              >
                <option value="">Selecione um parceiro</option>
                {partners.map((partner) => (
                  <option key={partner.id} value={partner.id}>
                    {partner.name}
                  </option>
                ))}
              </select>
            </div>
            <div className="col-md-4">
              <label htmlFor="ecosystem-role" className="form-label">
                Responsabilidade *
              </label>
              <select
                id="ecosystem-role"
                className="form-select"
                required
                value={role}
                onChange={(e) => setRole(e.target.value as PartnerRole)}
              >
                <option value="">Selecione a função</option>
                {Object.entries(roles).map(([code, label]) => (
                  <option key={code} value={code}>
                    {label}
                  </option>
                ))}
              </select>
            </div>
            <div className="col-md-auto">
              <button
                type="submit"
                className="btn btn-primary"
                disabled={!partnerId || !role || change.isPending}
              >
                {change.isPending && change.variables?.role !== null && (
                  <span
                    className="spinner-border spinner-border-sm me-1"
                    aria-hidden="true"
                  />
                )}
                Salvar vínculo
              </button>
            </div>
          </fieldset>
        </form>
      )}
    </div>
  );
}
