import { FormEvent, useState } from "react";
import { useSearchParams } from "react-router-dom";
import PageTitle from "../../components/PageTitle";
import { useProducts } from "../../api/product/useProducts";
import { useProductTypes } from "../../api/productType/useProductTypes";
import {
  Partner,
  PartnerTarget,
  partnerError,
  usePartners,
  useSavePartner,
} from "../../api/partner/usePartners";
import PartnerEcosystem from "./PartnerEcosystem";

function PartnerForm({
  partner,
  onClose,
}: {
  partner?: Partner;
  onClose: (message?: string) => void;
}) {
  const [name, setName] = useState(partner?.name ?? "");
  const [services, setServices] = useState(partner?.services ?? "");
  const [contact, setContact] = useState(partner?.contact ?? "");
  const save = useSavePartner();

  function submit(event: FormEvent) {
    event.preventDefault();
    save.mutate(
      {
        id: partner?.id,
        data: {
          name: name.trim(),
          services: services.trim(),
          contact: contact.trim() || null,
        },
      },
      {
        onSuccess: (saved) => onClose(`Ficha de ${saved.name} salva.`),
      },
    );
  }

  return (
    <form className="card card-body mb-3" onSubmit={submit}>
      <h3 className="h5">{partner ? "Editar parceiro" : "Novo parceiro"}</h3>
      <fieldset disabled={save.isPending}>
        <label className="form-label" htmlFor="partner-name">
          Nome do parceiro *
        </label>
        <input
          id="partner-name"
          className="form-control mb-3"
          required
          maxLength={191}
          value={name}
          onChange={(e) => setName(e.target.value)}
        />
        <label className="form-label" htmlFor="partner-services">
          Serviços e cobertura *
        </label>
        <textarea
          id="partner-services"
          className="form-control mb-3"
          required
          maxLength={1000}
          rows={2}
          value={services}
          onChange={(e) => setServices(e.target.value)}
        />
        <label className="form-label" htmlFor="partner-contact">
          Contato ou site
        </label>
        <input
          id="partner-contact"
          className="form-control mb-3"
          maxLength={512}
          value={contact}
          onChange={(e) => setContact(e.target.value)}
        />
        {save.isError && (
          <p className="alert alert-danger" role="alert">
            {partnerError(
              save.error,
              "Não foi possível salvar o parceiro. Confira o diretório antes de tentar novamente.",
            )}
          </p>
        )}
        <div className="d-flex gap-2">
          <button
            className="btn btn-primary"
            type="submit"
            disabled={save.isPending || !name.trim() || !services.trim()}
          >
            {save.isPending && (
              <span
                className="spinner-border spinner-border-sm me-2"
                aria-hidden="true"
              />
            )}
            Salvar parceiro
          </button>
          <button
            type="button"
            className="btn btn-outline-secondary"
            onClick={() => onClose()}
          >
            Cancelar
          </button>
        </div>
      </fieldset>
    </form>
  );
}

export default function PartnerDirectoryPage() {
  const [params, setParams] = useSearchParams();
  const directory = usePartners();
  const types = useProductTypes(true);
  const products = useProducts();
  const [form, setForm] = useState<Partner | "new" | null>(null);
  const [notice, setNotice] = useState("");
  const productId = params.get("productId");
  const typeId = params.get("productTypeId");
  const id = Number(productId ?? typeId);
  const target: PartnerTarget | null =
    Number.isSafeInteger(id) && id > 0
      ? { scope: productId ? "PRODUCT" : "PRODUCT_TYPE", id }
      : null;

  function choose(value: string) {
    if (!value) return setParams({});
    const [key, valueId] = value.split("/");
    setParams({ [key]: valueId });
  }

  return (
    <div>
      <PageTitle subtitle="Organize quem pode fabricar e entregar para cada tipo ou produto.">
        Parceiros
      </PageTitle>
      <section
        className="card card-body mb-4"
        aria-labelledby="ecosystem-heading"
      >
        <h2 id="ecosystem-heading" className="h4">
          Ecossistema de parceiros
        </h2>
        <label htmlFor="ecosystem-target" className="form-label">
          Tipo ou produto
        </label>
        <select
          id="ecosystem-target"
          className="form-select mb-3"
          value={
            productId
              ? `productId/${productId}`
              : typeId
                ? `productTypeId/${typeId}`
                : ""
          }
          onChange={(e) => choose(e.target.value)}
        >
          <option value="">Selecione um tipo ou produto</option>
          <optgroup label="Tipos de produto">
            {types.data?.map((type) => (
              <option key={type.id} value={`productTypeId/${type.id}`}>
                {type.internalName
                  ? `${type.internalName} · ${type.name}`
                  : type.name}
              </option>
            ))}
          </optgroup>
          <optgroup label="Produtos">
            {products.data?.map((product) => (
              <option key={product.id} value={`productId/${product.id}`}>
                {product.internalName ||
                  product.name ||
                  product.slug ||
                  `Produto #${product.id}`}
              </option>
            ))}
          </optgroup>
        </select>
        {(types.isError || products.isError) && (
          <p role="alert" className="text-danger">
            Não foi possível carregar todos os tipos e produtos.
          </p>
        )}
        {target && (
          <PartnerEcosystem
            key={`${target.scope}/${target.id}`}
            target={target}
            partners={directory.data ?? []}
          />
        )}
      </section>
      <section aria-labelledby="directory-heading">
        <div className="d-flex flex-wrap align-items-center justify-content-between gap-2 mb-3">
          <h2 id="directory-heading" className="h4 mb-0">
            Diretório de parceiros
          </h2>
          {form === null && (
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => {
                setNotice("");
                setForm("new");
              }}
            >
              Cadastrar parceiro
            </button>
          )}
        </div>
        {notice && (
          <p className="alert alert-success" role="status">
            {notice}
          </p>
        )}
        {form !== null && (
          <PartnerForm
            key={form === "new" ? "new" : form.id}
            partner={form === "new" ? undefined : form}
            onClose={(message) => {
              setForm(null);
              setNotice(message ?? "");
            }}
          />
        )}
        {directory.isLoading && <p role="status">Carregando parceiros…</p>}
        {directory.isError && (
          <p role="alert" className="alert alert-danger">
            Não foi possível consultar o diretório de parceiros.
          </p>
        )}
        {directory.data?.length === 0 && <p>Nenhum parceiro cadastrado.</p>}
        <ul className="list-group">
          {directory.data?.map((partner) => (
            <li
              key={partner.id}
              className="list-group-item d-flex flex-wrap gap-2 justify-content-between align-items-start"
            >
              <div className="text-break">
                <strong>{partner.name}</strong>
                <p className="mb-1">{partner.services}</p>
                {partner.contact && (
                  <p className="small text-muted mb-0">{partner.contact}</p>
                )}
              </div>
              <button
                type="button"
                className="btn btn-sm btn-outline-secondary"
                aria-label={`Editar ${partner.name}`}
                disabled={form !== null}
                onClick={() => {
                  setNotice("");
                  setForm(partner);
                }}
              >
                Editar
              </button>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
