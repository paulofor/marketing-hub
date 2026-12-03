import ProductFichasPage from "./pages/product/ProductFichasPage";
import ExecutionFinancePage from "./pages/financial/ExecutionFinancePage";
import ChatgptAdsPage from "./pages/chatgptads/ChatgptAdsPage";
import ProductModelingPage from "./pages/product/ProductModelingPage";
import ProductBigIdeaPage from "./pages/product/ProductBigIdeaPage";
import CatalogoVivoOpalaPage from "./pages/catalogoVivo/CatalogoVivoOpalaPage";
import LearningCyclesPage from "./pages/learningCycle/LearningCyclesPage";
import {
  Navigate,
  Route,
  Routes,
  useLocation,
  useParams,
} from "react-router-dom";

import FacebookAccountsPage from "./pages/FacebookAccountsPage";
import InstagramAccountsPage from "./pages/InstagramAccountsPage";
import TiktokAccountsPage from "./pages/tiktok/TiktokAccountsPage";
import MediaListPage from "./pages/media/MediaListPage";
import NewMediaPage from "./pages/media/NewMediaPage";
import MediaDetailPage from "./pages/media/MediaDetailPage";
import CoursePlanListPage from "./pages/course/CoursePlanListPage";
import NewCoursePlanPage from "./pages/course/NewCoursePlanPage";
import CoursePlanDetailPage from "./pages/course/CoursePlanDetailPage";
import ProductListPage from "./pages/product/ProductListPage";
import AllProductsPage from "./pages/product/AllProductsPage";
import ProductsInPlayPage from "./pages/product/ProductsInPlayPage";
import NewProductPage from "./pages/product/NewProductPage";
import EditProductPage from "./pages/product/EditProductPage";
import ProductFinancialPage from "./pages/product/ProductFinancialPage";
import ProductValueChainHistoryPage from "./pages/product/ProductValueChainHistoryPage";
import ProductExecutionProfilesPage from "./pages/product/ProductExecutionProfilesPage";
import ProductProcessActivityExecutionsPage from "./pages/product/ProductProcessActivityExecutionsPage";
import ProductExperimentComparisonPage from "./pages/product/ProductExperimentComparisonPage";
import ProductVideoImagesPage from "./pages/product/ProductVideoImagesPage";
import ProductPdeVersionsPage from "./pages/product/ProductPdeVersionsPage";
import ProductPdeVideosPage from "./pages/product/ProductPdeVideosPage";
import PdeFirstFoldCopyEditorPage from "./pages/product/PdeFirstFoldCopyEditorPage";
import ProductOrganicVideoPlanPage from "./pages/product/ProductOrganicVideoPlanPage";
import ProductAdsPage from "./pages/product/ProductAdsPage";
import ProductScientificArticlesPage from "./pages/product/ProductScientificArticlesPage";
import PartnerDirectoryPage from "./pages/partner/PartnerDirectoryPage";
import ProductTypeCatalogPage from "./pages/productType/ProductTypeCatalogPage";
import ProductDiscoveryPage from "./pages/productDiscovery/ProductDiscoveryPage";
import ProductDiscoveryCycleDetailPage from "./pages/productDiscovery/ProductDiscoveryCycleDetailPage";
import ProductSalesVideoPage from "./pages/salesVideo/ProductSalesVideoPage";
import SalesVideoProfileDetailPage from "./pages/salesVideo/SalesVideoProfileDetailPage";
import AppIdeaListPage from "./pages/appIdea/AppIdeaListPage";
import NewAppIdeaPage from "./pages/appIdea/NewAppIdeaPage";
import SuccessProductListPage from "./pages/successProduct/SuccessProductListPage";
import NewSuccessProductPage from "./pages/successProduct/NewSuccessProductPage";
import SuccessProductDetailPage from "./pages/successProduct/SuccessProductDetailPage";
import EditSuccessProductPage from "./pages/successProduct/EditSuccessProductPage";
import InstagramPostsPage from "./pages/post/InstagramPostsPage";
import SocialDistributionPage from "./pages/socialDistribution/SocialDistributionPage";
import NicheListPage from "./pages/niche/NicheListPage";
import NicheVideoProductionPage from "./pages/niche/NicheVideoProductionPage";
import AiServiceListPage from "./pages/aiService/AiServiceListPage";
import NewAiServicePage from "./pages/aiService/NewAiServicePage";
import EditAiServicePage from "./pages/aiService/EditAiServicePage";
import OpenAiModelListPage from "./pages/openaiModel/OpenAiModelListPage";
import NewOpenAiModelPage from "./pages/openaiModel/NewOpenAiModelPage";
import EditOpenAiModelPage from "./pages/openaiModel/EditOpenAiModelPage";
import MicroserviceListPage from "./pages/microservice/MicroserviceListPage";
import NewMicroservicePage from "./pages/microservice/NewMicroservicePage";
import EditMicroservicePage from "./pages/microservice/EditMicroservicePage";
import EditVpsHostInventoryPage from "./pages/microservice/EditVpsHostInventoryPage";
import OperationalInventoryPage from "./pages/microservice/OperationalInventoryPage";
import DifferentiatedTechnologyListPage from "./pages/differentiatedTechnology/DifferentiatedTechnologyListPage";
import NewDifferentiatedTechnologyPage from "./pages/differentiatedTechnology/NewDifferentiatedTechnologyPage";
import EditDifferentiatedTechnologyPage from "./pages/differentiatedTechnology/EditDifferentiatedTechnologyPage";
import MicroserviceExceptionListPage from "./pages/microservice/MicroserviceExceptionListPage";
import PipelineCrudPage from "./pages/pipeline/PipelineCrudPage";
import ExperimentListPage from "./pages/experiment/ExperimentListPage";
import NewExperimentPage from "./pages/experiment/NewExperimentPage";
import ManualExperimentWizardPage from "./pages/experiment/ManualExperimentWizardPage";
import ExperimentDetailPage from "./pages/experiment/ExperimentDetailPage";
import ExperimentCockpitPage from "./pages/experiment/ExperimentCockpitPage";
import EditExperimentPage from "./pages/experiment/EditExperimentPage";
import InstantFormDetailPage from "./pages/experiment/InstantFormDetailPage";
import ExperimentEmailDetailPage from "./pages/experiment/ExperimentEmailDetailPage";
import ExperimentAdSetWorkflowPage from "./pages/experiment/ExperimentAdSetWorkflowPage";
import ExperimentAdSetJobDetailPage from "./pages/experiment/ExperimentAdSetJobDetailPage";
import ExperimentFrameworkImageDetailsPage from "./pages/experiment/ExperimentFrameworkImageDetailsPage";
import ExperimentFacebookApiLogsPage from "./pages/experiment/ExperimentFacebookApiLogsPage";
import ExperimentPipelineJobsPage from "./pages/experiment/ExperimentPipelineJobsPage";
import ExperimentGeraLandingExecutionDetailPage from "./pages/experiment/ExperimentGeraLandingExecutionDetailPage";
import ExperimentGeraLandingProvisionalHtmlPage from "./pages/experiment/ExperimentGeraLandingProvisionalHtmlPage";
import NicheDetailPage from "./pages/niche/NicheDetailPage";
import HypothesisDetailPage from "./pages/hypothesis/HypothesisDetailPage";
import NewHypothesisVersionPage from "./pages/hypothesis/NewHypothesisVersionPage";
import HypothesesPage from "./pages/hypothesis/HypothesesPage";
import HypothesisListPage from "./pages/hypothesis/HypothesisListPage";
import HypothesisPainStageExecutionDetailPage from "./pages/hypothesis/HypothesisPainStageExecutionDetailPage";
import HypothesisPipelineSummaryPage from "./pages/hypothesis/HypothesisPipelineSummaryPage";
import AppLayout from "./app/AppLayout";
import AnglesPage from "./pages/AnglesPage";
import VisualProofsPage from "./pages/VisualProofsPage";
import EmotionalTriggersPage from "./pages/EmotionalTriggersPage";
import LandingPreview from "./pages/landing/LandingPreview";
import AnalyticsDashboard from "./pages/landing/AnalyticsDashboard";
import FunnelListPage from "./pages/funnel/FunnelListPage";
import NewFunnelPage from "./pages/funnel/NewFunnelPage";
import EditFunnelPage from "./pages/funnel/EditFunnelPage";
import ChatDialogListPage from "./pages/chatDialog/ChatDialogListPage";
import NewChatDialogPage from "./pages/chatDialog/NewChatDialogPage";
import PromptEntitiesPage from "./pages/prompt/PromptEntitiesPage";
import PromptAttributesPage from "./pages/prompt/PromptAttributesPage";
import NewPromptEntityPage from "./pages/prompt/NewPromptEntityPage";
import PromptEntityDescriptionPage from "./pages/prompt/PromptEntityDescriptionPage";
import AgentListPage from "./pages/agent/AgentListPage";
import PersonaLibraryPage from "./pages/agent/PersonaLibraryPage";
import NewAgentPage from "./pages/agent/NewAgentPage";
import EditAgentPage from "./pages/agent/EditAgentPage";
import AgentWorkspacePage from "./pages/agent/AgentWorkspacePage";
import AgentDetailPage from "./pages/agent/AgentDetailPage";
import ActiveAgentTasksPage from "./pages/agent/ActiveAgentTasksPage";
import AgentThemePage from "./pages/agent/AgentThemePage";
import SystemImprovementsPage from "./pages/systemImprovement/SystemImprovementsPage";
import BusinessProcessesPage from "./pages/businessProcess/BusinessProcessesPage";
import IndependentBusinessProcessExecutionsPage from "./pages/businessProcess/IndependentBusinessProcessExecutionsPage";
import IndependentBusinessProcessExecutionDetailPage from "./pages/businessProcess/IndependentBusinessProcessExecutionDetailPage";
import BusinessProcessActivityDocumentsPage from "./pages/businessProcess/BusinessProcessActivityDocumentsPage";
import BusinessProcessActivityExecutionsPage from "./pages/businessProcess/BusinessProcessActivityExecutionsPage";
import BusinessProcessChainsPage from "./pages/businessProcessChain/BusinessProcessChainsPage";
import AgentLearningDashboardPage from "./pages/agentLearning/AgentLearningDashboardPage";
import { ToastContainer } from "react-toastify";
import "react-toastify/dist/ReactToastify.css";
import MainNavigation from "./components/MainNavigation";
import "./App.css";
import FacebookCampaignExperimentsPage from "./pages/facebook/FacebookCampaignExperimentsPage";
import FacebookExperimentsReadyPage from "./pages/facebook/FacebookExperimentsReadyPage";
import GlobalAutomationAlerts from "./components/GlobalAutomationAlerts";
import AiGenerationListPage from "./pages/ai/AiGenerationListPage";
import ImageGeneratorPage from "./pages/ai/ImageGeneratorPage";
import AiWorkerPendingRequestsPage from "./pages/ai/AiWorkerPendingRequestsPage";
import PrivacyPolicySettingsPage from "./pages/settings/PrivacyPolicySettingsPage";
import EmailSettingsPage from "./pages/settings/EmailSettingsPage";
import WhatsAppConsolePage from "./pages/whatsapp/WhatsAppConsolePage";
import LeadPortalExperimentMetricsPage from "./pages/leadPortal/LeadPortalExperimentMetricsPage";
import TemporaryCheckoutPage from "./pages/leadPortal/TemporaryCheckoutPage";
import LeadPortalImagesPage from "./pages/leadPortal/LeadPortalImagesPage";
import LeadPortalImagePackageDetailPage from "./pages/leadPortal/LeadPortalImagePackageDetailPage";
import LeadPortalSimpleFormStylesPage from "./pages/leadPortal/LeadPortalSimpleFormStylesPage";
import LeadPortalImagePromptPage from "./pages/leadPortal/LeadPortalImagePromptPage";
import LeadPortalFormResponsesPage from "./pages/leadPortal/LeadPortalFormResponsesPage";
import LeadPortalEmailTemplatePage from "./pages/leadPortal/LeadPortalEmailTemplatePage";
import PromptListPage from "./pages/promptTemplate/PromptListPage";
import NewPromptPage from "./pages/promptTemplate/NewPromptPage";
import EditPromptPage from "./pages/promptTemplate/EditPromptPage";
import AiPromptSchemaTemplateListPage from "./pages/aiPromptSchemaTemplate/AiPromptSchemaTemplateListPage";
import EditAiPromptSchemaTemplatePage from "./pages/aiPromptSchemaTemplate/EditAiPromptSchemaTemplatePage";
import PromptDomainListPage from "./pages/promptDomain/PromptDomainListPage";
import NewPromptDomainPage from "./pages/promptDomain/NewPromptDomainPage";
import EditPromptDomainPage from "./pages/promptDomain/EditPromptDomainPage";
import TargetingRecentQueriesPage from "./pages/targeting/TargetingRecentQueriesPage";
import OprmRoutinePage from "./pages/oprm/OprmRoutinePage";
import OprmOfferPage from "./pages/oprm/OprmOfferPage";
import OprmEvidencePage from "./pages/oprm/OprmEvidencePage";
import OprmFeedbackPage from "./pages/oprm/OprmFeedbackPage";
import OprmOperationsPage from "./pages/oprm/OprmOperationsPage";
import OprmOccupationCatalogPage from "./pages/oprm/OprmOccupationCatalogPage";
import OprmCnaeVolumePage from "./pages/oprm/OprmCnaeVolumePage";
import OprmCnaeDetailPlaceholderPage from "./pages/oprm/OprmCnaeDetailPlaceholderPage";
import OprmCnaePipelineStageDetailPage from "./pages/oprm/OprmCnaePipelineStageDetailPage";
import OprmNichoCnaeV2PipelinePage from "./pages/oprm/OprmNichoCnaeV2PipelinePage";
import OprmNichoCnaeV2JobDetailPage from "./pages/oprm/OprmNichoCnaeV2JobDetailPage";
import OprmNichoCnaeV3PipelinePage from "./pages/oprm/OprmNichoCnaeV3PipelinePage";
import OprmEnrichedNicheDetailPage from "./pages/oprm/OprmEnrichedNicheDetailPage";
import OprmGeneralAudiencesPage from "./pages/oprm/OprmGeneralAudiencesPage";
import OprmJobsPage from "./pages/oprm/OprmJobsPage";
import OprmGeneralAudienceSeedDetailPage from "./pages/oprm/OprmGeneralAudienceSeedDetailPage";
import OprmGeneralAudienceSubnicheDetailPage from "./pages/oprm/OprmGeneralAudienceSubnicheDetailPage";
import MoisWorkspacePage from "./pages/mois/MoisWorkspacePage";
import MoisReferenceIntakePage from "./pages/mois/MoisReferenceIntakePage";
import MoisExtractionPage from "./pages/mois/MoisExtractionPage";
import MoisLibraryPage from "./pages/mois/MoisLibraryPage";
import MoisSalesPagesLibraryPage from "./pages/mois/MoisSalesPagesLibraryPage";
import MoisSalesPagesPipelinePage from "./pages/mois/MoisSalesPagesPipelinePage";
import MarketRadarPage from "./pages/mois/MarketRadarPage";
import MoisSalesPageLibraryDetailPage from "./pages/mois/MoisSalesPageLibraryDetailPage";
import MoisSalesPageDossierPage from "./pages/mois/MoisSalesPageDossierPage";
import MoisComparisonPage from "./pages/mois/MoisComparisonPage";
import MoisOfferBuilderPage from "./pages/mois/MoisOfferBuilderPage";
import MoisResearchSourcesPage from "./pages/mois/MoisResearchSourcesPage";
import MoisAutoCollectionPage from "./pages/mois/MoisAutoCollectionPage";
import MoisAutomaticCollectionsPage from "./pages/mois/MoisAutomaticCollectionsPage";
import MoisCollectionJobDetailPage from "./pages/mois/MoisCollectionJobDetailPage";
import MdsWorkspacePage from "./pages/mds/MdsWorkspacePage";
import MdsRequestDetailPage from "./pages/mds/MdsRequestDetailPage";
import MdsArtifactsPage from "./pages/mds/MdsArtifactsPage";
import MdsReportPage from "./pages/mds/MdsReportPage";
import HotmartPage from "./pages/hotmart/HotmartPage";
import ClickbasePage from "./pages/clickbase/ClickbasePage";
import OpsMonitorPage from "./pages/OpsMonitorPage";
import CommercialPlanningPage from "./pages/planning/CommercialPlanningPage";
import OpportunityDossiersPage from "./pages/opportunity/OpportunityDossiersPage";
import FashionChatPage from "./pages/fashionChat/FashionChatPage";
import FashionChatValidationPage from "./pages/fashionChat/FashionChatValidationPage";
import VideoHubPage from "./pages/video/VideoHubPage";
import VideoProviderManagementPage from "./pages/video/VideoProviderManagementPage";
import CreativeVideoReviewPage from "./pages/creative/CreativeVideoReviewPage";
import WinningAdsLibraryPage from "./pages/creative/WinningAdsLibraryPage";
import AudioVideoStudioPage from "./pages/audioVideoStudio/AudioVideoStudioPage";
import AudioVideoStudioProjectsPage from "./pages/audioVideoStudio/AudioVideoStudioProjectsPage";
import ResearchIntelligenceLibraryPage from "./pages/audioVideoStudio/ResearchIntelligenceLibraryPage";
import AudioVideoStudioVideoAnalysisResultPage from "./pages/audioVideoStudio/AudioVideoStudioVideoAnalysisResultPage";
import AudioVideoStudioVideosAnalysisPage from "./pages/audioVideoStudio/AudioVideoStudioVideosAnalysisPage";
import PdeVideoProductionPage from "./pages/pdeVideoProduction/PdeVideoProductionPage";
import HomePage from "./pages/HomePage";
import VideoProviderFinancePage from "./pages/financial/VideoProviderFinancePage";
import VideoFinancePage from "./pages/financial/VideoFinancePage";
import FinancialPlansPage from "./pages/financial/FinancialPlansPage";
import DirectRecruitmentLandingPage from "./pages/public/DirectRecruitmentLandingPage";

function LegacyNicheRedirect() {
  const { nicheId } = useParams();
  return <Navigate to={nicheId ? `/niches/${nicheId}` : "/niches"} replace />;
}

function LegacyHypothesisRedirect() {
  const { nicheId, hypothesisId } = useParams();
  if (nicheId && hypothesisId) {
    return (
      <Navigate to={`/niches/${nicheId}/hypotheses/${hypothesisId}`} replace />
    );
  }
  return <Navigate to={nicheId ? `/niches/${nicheId}` : "/niches"} replace />;
}

export default function App() {
  const location = useLocation();
  if (location.pathname.startsWith("/participar/")) {
    return (
      <>
        <Routes>
          <Route
            path="/participar/:token"
            element={<DirectRecruitmentLandingPage />}
          />
          <Route path="*" element={<DirectRecruitmentLandingPage />} />
        </Routes>
        <ToastContainer position="top-right" />
      </>
    );
  }
  return (
    <div className="app-shell">
      <MainNavigation />
      <div className="app-shell__content">
        <main className="app-shell__main">
          <div className="container-fluid py-4">
            {location.pathname !== "/chatgpt-ads" && <GlobalAutomationAlerts />}
            <Routes>
              <Route path="/" element={<HomePage />} />
              <Route
                path="/accounts/facebook"
                element={<FacebookAccountsPage />}
              />
              <Route
                path="/accounts/instagram"
                element={<InstagramAccountsPage />}
              />
              <Route path="/accounts/tiktok" element={<TiktokAccountsPage />} />
              <Route
                path="/accounts/instagram/:id/posts"
                element={<InstagramPostsPage />}
              />
              <Route
                path="/social-distribution"
                element={<SocialDistributionPage />}
              />
              <Route path="/chatgpt-ads" element={<ChatgptAdsPage />} />
              <Route path="/media" element={<MediaListPage />} />
              <Route path="/media/new" element={<NewMediaPage />} />
              <Route path="/media/:id" element={<MediaDetailPage />} />
              <Route path="/courses" element={<CoursePlanListPage />} />
              <Route path="/courses/new" element={<NewCoursePlanPage />} />
              <Route path="/courses/:id" element={<CoursePlanDetailPage />} />
              <Route path="/app-ideas" element={<AppIdeaListPage />} />
              <Route path="/app-ideas/new" element={<NewAppIdeaPage />} />
              <Route
                path="/product-modeling"
                element={<ProductModelingPage />}
              />
              <Route path="/products" element={<ProductListPage />} />
              <Route
                path="/products/:productId/fichas"
                element={<ProductFichasPage />}
              />
              <Route path="/products/all" element={<AllProductsPage />} />
              <Route
                path="/products/in-play"
                element={<ProductsInPlayPage />}
              />
              <Route path="/partners" element={<PartnerDirectoryPage />} />
              <Route
                path="/product-types"
                element={<ProductTypeCatalogPage />}
              />
              <Route
                path="/product-discovery"
                element={<ProductDiscoveryPage />}
              />
              <Route
                path="/product-discovery/cycles/:cycleId"
                element={<ProductDiscoveryCycleDetailPage />}
              />
              <Route path="/products/new" element={<NewProductPage />} />
              <Route
                path="/products/:id/big-idea"
                element={<ProductBigIdeaPage />}
              />
              <Route path="/products/:id/edit" element={<EditProductPage />} />
              <Route
                path="/products/:productId/financial"
                element={<ProductFinancialPage />}
              />
              <Route
                path="/products/:productId/value-chain-history"
                element={<ProductValueChainHistoryPage />}
              />
              <Route
                path="/products/:productId/execution-profiles"
                element={<ProductExecutionProfilesPage />}
              />
              <Route
                path="/products/:productId/value-chain-history/processes/:processDefinitionId/activities"
                element={<ProductProcessActivityExecutionsPage />}
              />
              <Route
                path="/products/:productId/experiment-comparison"
                element={<ProductExperimentComparisonPage />}
              />
              <Route
                path="/products/:productId/ads"
                element={<ProductAdsPage />}
              />
              <Route
                path="/products/:productId/video-images"
                element={<ProductVideoImagesPage />}
              />
              <Route
                path="/products/:productId/scientific-articles"
                element={<ProductScientificArticlesPage />}
              />
              <Route
                path="/products/:productId/pde-versions"
                element={<ProductPdeVersionsPage />}
              />
              <Route
                path="/products/:productId/pde-videos"
                element={<ProductPdeVideosPage />}
              />
              <Route
                path="/pde-copy"
                element={<PdeFirstFoldCopyEditorPage />}
              />
              <Route
                path="/products/:productId/organic-videos"
                element={<ProductOrganicVideoPlanPage />}
              />
              <Route
                path="/products/:productId/sales-videos"
                element={<ProductSalesVideoPage />}
              />
              <Route
                path="/sales-videos/profiles/:profileId"
                element={<SalesVideoProfileDetailPage />}
              />
              <Route
                path="/success-products"
                element={<SuccessProductListPage />}
              />
              <Route
                path="/success-products/new"
                element={<NewSuccessProductPage />}
              />
              <Route
                path="/success-products/:id"
                element={<SuccessProductDetailPage />}
              />
              <Route
                path="/success-products/:id/edit"
                element={<EditSuccessProductPage />}
              />
              <Route path="/niches" element={<AppLayout />}>
                <Route index element={<NicheListPage />} />
                <Route path="new" element={<Navigate to=".." replace />} />
                <Route path=":nicheId" element={<NicheDetailPage />} />
                <Route
                  path=":nicheId/video-production"
                  element={<NicheVideoProductionPage />}
                />
                <Route path=":nicheId/edit" element={<LegacyNicheRedirect />} />
                <Route
                  path=":nicheId/hypotheses/new"
                  element={<LegacyNicheRedirect />}
                />
                <Route
                  path=":nicheId/hypothesis-pipeline/summary"
                  element={<HypothesisPipelineSummaryPage />}
                />
                <Route
                  path=":nicheId/hypothesis-pipeline/:stageSlug/stage-executions/:jobId"
                  element={<HypothesisPainStageExecutionDetailPage />}
                />
                <Route
                  path=":nicheId/hypotheses/:hypothesisId"
                  element={<HypothesisDetailPage />}
                />
                <Route
                  path=":nicheId/hypotheses/:hypothesisId/edit"
                  element={<LegacyHypothesisRedirect />}
                />
                <Route
                  path=":nicheId/hypotheses/:hypothesisId/versions/new"
                  element={<NewHypothesisVersionPage />}
                />
              </Route>
              <Route path="/experiments" element={<ExperimentListPage />} />
              <Route path="/planning" element={<CommercialPlanningPage />} />
              <Route
                path="/planning/:planId"
                element={<CommercialPlanningPage />}
              />
              <Route
                path="/monthly-planning"
                element={<CommercialPlanningPage monthly />}
              />
              <Route
                path="/monthly-planning/:planId"
                element={<CommercialPlanningPage monthly />}
              />
              <Route
                path="/opportunities"
                element={<OpportunityDossiersPage />}
              />
              <Route path="/experiments/new" element={<NewExperimentPage />} />
              <Route
                path="/experiments/manual/new"
                element={<ManualExperimentWizardPage />}
              />
              <Route path="/experiments/:id" element={<AppLayout />}>
                <Route index element={<ExperimentDetailPage />} />
                <Route path="cockpit" element={<ExperimentCockpitPage />} />
                <Route path="edit" element={<EditExperimentPage />} />
                <Route
                  path="instant-forms/:instantFormId"
                  element={<InstantFormDetailPage />}
                />
                <Route
                  path="emails/:emailStepId"
                  element={<ExperimentEmailDetailPage />}
                />
                <Route
                  path="adset-workflow"
                  element={<ExperimentAdSetWorkflowPage />}
                />
                <Route
                  path="facebook-api-logs"
                  element={<ExperimentFacebookApiLogsPage />}
                />
                <Route
                  path="pipeline-jobs"
                  element={<ExperimentPipelineJobsPage />}
                />
                <Route
                  path="geralanding/stage-executions/:jobId"
                  element={<ExperimentGeraLandingExecutionDetailPage />}
                />
                <Route
                  path="geralanding/stage-executions/:jobId/provisional-html"
                  element={<ExperimentGeraLandingProvisionalHtmlPage />}
                />
                <Route
                  path="adset-workflow/jobs/:jobId"
                  element={<ExperimentAdSetJobDetailPage />}
                />
                <Route
                  path="framework-images"
                  element={<ExperimentFrameworkImageDetailsPage />}
                />
              </Route>
              <Route path="/hypotheses" element={<HypothesisListPage />} />
              <Route path="/hypotheses/board" element={<HypothesesPage />} />
              <Route path="/ai-services" element={<AiServiceListPage />} />
              <Route path="/ai-services/new" element={<NewAiServicePage />} />
              <Route
                path="/ai-services/:id/edit"
                element={<EditAiServicePage />}
              />
              <Route path="/openai-models" element={<OpenAiModelListPage />} />
              <Route
                path="/openai-models/new"
                element={<NewOpenAiModelPage />}
              />
              <Route
                path="/openai-models/:id/edit"
                element={<EditOpenAiModelPage />}
              />
              <Route
                path="/catalogo-vivo/opala"
                element={<CatalogoVivoOpalaPage />}
              />
              <Route path="/agents" element={<AgentListPage />} />
              <Route path="/agent-tasks" element={<ActiveAgentTasksPage />} />
              <Route
                path="/agent-learning"
                element={<AgentLearningDashboardPage />}
              />
              <Route
                path="/business-processes"
                element={<BusinessProcessesPage />}
              />
              <Route
                path="/business-process-executions"
                element={<IndependentBusinessProcessExecutionsPage />}
              />
              <Route
                path="/business-process-executions/:executionId"
                element={<IndependentBusinessProcessExecutionDetailPage />}
              />
              <Route
                path="/business-processes/retired"
                element={<BusinessProcessesPage catalogMode="retired" />}
              />
              <Route
                path="/business-processes/:processDefinitionId/activities/:activityId/documents"
                element={<BusinessProcessActivityDocumentsPage />}
              />
              <Route
                path="/business-processes/:processDefinitionId/activities/:activityId/executions"
                element={<BusinessProcessActivityExecutionsPage />}
              />
              <Route
                path="/business-processes/:processDefinitionId/documents"
                element={<BusinessProcessActivityDocumentsPage />}
              />
              <Route
                path="/business-process-chains/learning-cycles"
                element={<LearningCyclesPage />}
              />
              <Route
                path="/business-process-chains"
                element={<BusinessProcessChainsPage />}
              />
              <Route path="/agents/personas" element={<PersonaLibraryPage />} />
              <Route path="/agents/new" element={<NewAgentPage />} />
              <Route path="/agents/:id" element={<AgentWorkspacePage />} />
              <Route path="/agents/:id/details" element={<AgentDetailPage />} />
              <Route path="/agents/:id/edit" element={<EditAgentPage />} />
              <Route
                path="/system-improvements"
                element={<SystemImprovementsPage />}
              />
              <Route path="/agent-themes" element={<AgentThemePage />} />
              <Route path="/microservices" element={<MicroserviceListPage />} />
              <Route
                path="/microservices/vps-inventory"
                element={<OperationalInventoryPage />}
              />
              <Route
                path="/microservices/vps-inventory/:host/edit"
                element={<EditVpsHostInventoryPage />}
              />
              <Route
                path="/microservices/errors"
                element={<MicroserviceExceptionListPage />}
              />
              <Route
                path="/microservices/new"
                element={<NewMicroservicePage />}
              />
              <Route
                path="/microservices/:id/edit"
                element={<EditMicroservicePage />}
              />
              <Route path="/pipelines" element={<PipelineCrudPage />} />
              <Route
                path="/differentiated-technologies"
                element={<DifferentiatedTechnologyListPage />}
              />
              <Route
                path="/differentiated-technologies/new"
                element={<NewDifferentiatedTechnologyPage />}
              />
              <Route
                path="/differentiated-technologies/:id/edit"
                element={<EditDifferentiatedTechnologyPage />}
              />
              <Route
                path="/ai/generations"
                element={<AiGenerationListPage />}
              />
              <Route
                path="/ai/image-generator"
                element={<ImageGeneratorPage />}
              />
              <Route path="/videos" element={<VideoHubPage />} />
              <Route
                path="/audio-video-studio"
                element={<AudioVideoStudioPage />}
              />
              <Route
                path="/audio-video-studio/projects"
                element={<AudioVideoStudioProjectsPage />}
              />
              <Route
                path="/audio-video-studio/research-library"
                element={<ResearchIntelligenceLibraryPage />}
              />
              <Route
                path="/audio-video-studio/videos-analysis"
                element={<AudioVideoStudioVideosAnalysisPage />}
              />
              <Route
                path="/audio-video-studio/videos-analysis/:referenceId/results"
                element={<AudioVideoStudioVideoAnalysisResultPage />}
              />
              <Route
                path="/audio-video-studio/projects/:projectId"
                element={<AudioVideoStudioPage />}
              />
              <Route
                path="/pde-video-production"
                element={<PdeVideoProductionPage />}
              />
              <Route
                path="/videos/providers"
                element={<VideoProviderManagementPage />}
              />
              <Route
                path="/financial/execution"
                element={<ExecutionFinancePage />}
              />
              <Route path="/financial/videos" element={<VideoFinancePage />} />
              <Route path="/financial/plans" element={<FinancialPlansPage />} />
              <Route
                path="/financial/video-providers"
                element={<VideoProviderFinancePage />}
              />
              <Route
                path="/creative-video-review"
                element={<CreativeVideoReviewPage />}
              />
              <Route
                path="/winning-ads-library"
                element={<WinningAdsLibraryPage />}
              />
              <Route
                path="/ai/pending-requests"
                element={<AiWorkerPendingRequestsPage />}
              />
              <Route path="/fashion-chat" element={<FashionChatPage />} />
              <Route
                path="/settings/fashion-chat-validation"
                element={<FashionChatValidationPage />}
              />
              <Route
                path="/targeting/recent-queries"
                element={<TargetingRecentQueriesPage />}
              />
              <Route path="/oprm" element={<OprmCnaeVolumePage />} />
              <Route
                path="/oprm/cnaes/:cnaeCode"
                element={<OprmCnaeDetailPlaceholderPage />}
              />
              <Route
                path="/oprm/cnaes/:cnaeCode/subnichos/:researchCycleId"
                element={<OprmCnaeDetailPlaceholderPage />}
              />
              <Route
                path="/oprm/cnaes/:cnaeCode/pipeline/:researchCycleId/stages/:stageCode"
                element={<OprmCnaePipelineStageDetailPage />}
              />
              <Route
                path="/oprm/cnaes/:cnaeCode/pipeline-v2"
                element={<OprmNichoCnaeV2PipelinePage />}
              />
              <Route
                path="/oprm/cnaes/:cnaeCode/pipeline-v3"
                element={<OprmNichoCnaeV3PipelinePage />}
              />
              <Route
                path="/oprm/cnaes/:cnaeCode/pipeline-v2/jobs/:jobId"
                element={<OprmNichoCnaeV2JobDetailPage />}
              />
              <Route path="/mois" element={<MoisWorkspacePage />} />
              <Route path="/market-radar" element={<MarketRadarPage />} />
              <Route
                path="/mois/references/new"
                element={<MoisReferenceIntakePage />}
              />
              <Route
                path="/mois/research-sources"
                element={<MoisResearchSourcesPage />}
              />
              <Route
                path="/mois/auto-collection"
                element={<MoisAutoCollectionPage />}
              />
              <Route
                path="/mois/automatic-collections"
                element={<MoisAutomaticCollectionsPage />}
              />
              <Route
                path="/mois/automatic-collections/:jobId"
                element={<MoisCollectionJobDetailPage />}
              />
              <Route path="/mois/extraction" element={<MoisExtractionPage />} />
              <Route path="/mois/library" element={<MoisLibraryPage />} />
              <Route
                path="/mois/sales-pages-library"
                element={<MoisSalesPagesLibraryPage />}
              />
              <Route
                path="/mois/sales-pages-library/pipeline"
                element={<MoisSalesPagesPipelinePage />}
              />
              <Route
                path="/mois/sales-pages-library/:pageId"
                element={<MoisSalesPageLibraryDetailPage />}
              />
              <Route
                path="/mois/sales-pages-library/:pageId/dossier"
                element={<MoisSalesPageDossierPage />}
              />
              <Route path="/mois/comparison" element={<MoisComparisonPage />} />
              <Route path="/mois/builder" element={<MoisOfferBuilderPage />} />
              <Route path="/mds" element={<MdsWorkspacePage />} />
              <Route
                path="/mds/requests/:requestId"
                element={<MdsRequestDetailPage />}
              />
              <Route
                path="/mds/requests/:requestId/artifacts"
                element={<MdsArtifactsPage />}
              />
              <Route
                path="/mds/reports/:requestId"
                element={<MdsReportPage />}
              />
              <Route path="/hotmart" element={<HotmartPage />} />
              <Route path="/clickbase" element={<ClickbasePage />} />
              <Route
                path="/oprm/routine/:occupationSeedRef"
                element={<OprmRoutinePage />}
              />
              <Route
                path="/oprm/offer/:occupationSeedRef"
                element={<OprmOfferPage />}
              />
              <Route
                path="/oprm/evidence/:occupationSeedRef"
                element={<OprmEvidencePage />}
              />
              <Route
                path="/oprm/feedback/:occupationSeedRef"
                element={<OprmFeedbackPage />}
              />
              <Route path="/oprm/operations" element={<OprmOperationsPage />} />
              <Route path="/oprm/jobs" element={<OprmJobsPage />} />
              <Route
                path="/oprm/pipeline"
                element={<Navigate to="/oprm" replace />}
              />
              <Route
                path="/oprm/general-audiences"
                element={<OprmGeneralAudiencesPage />}
              />
              <Route
                path="/oprm/general-audiences/seeds/:seedId"
                element={<OprmGeneralAudienceSeedDetailPage />}
              />
              <Route
                path="/oprm/general-audiences/subniches/:subnicheId"
                element={<OprmGeneralAudienceSubnicheDetailPage />}
              />
              <Route
                path="/oprm/enriched-niches/profile/:profileId"
                element={<OprmEnrichedNicheDetailPage />}
              />
              <Route
                path="/oprm/pipeline/niche-research-seed-builder/:researchCycleId"
                element={<Navigate to="/oprm" replace />}
              />
              <Route
                path="/oprm/occupations"
                element={<OprmOccupationCatalogPage />}
              />
              <Route
                path="/oprm/cnaes-volume"
                element={<OprmCnaeVolumePage />}
              />
              <Route path="/angles" element={<AnglesPage />} />
              <Route path="/visual-proofs" element={<VisualProofsPage />} />
              <Route
                path="/emotional-triggers"
                element={<EmotionalTriggersPage />}
              />
              <Route path="/landing/:id" element={<LandingPreview />} />
              <Route path="/analytics" element={<AnalyticsDashboard />} />
              <Route path="/ops-monitor" element={<OpsMonitorPage />} />
              <Route
                path="/ops-monitor/pde"
                element={
                  <OpsMonitorPage
                    defaultCriticalityFilter="CRITICAL"
                    defaultTypeFilter="PDE"
                    title="Saúde PDE 24/7"
                    subtitle="Monitoramento das versões PDE produtivas que recebem clientes e tráfego pago."
                    pdeFocus
                  />
                }
              />
              <Route path="/funnels" element={<FunnelListPage />} />
              <Route path="/funnels/new" element={<NewFunnelPage />} />
              <Route path="/funnels/:id/edit" element={<EditFunnelPage />} />
              <Route
                path="/lead-portal/metrics"
                element={<LeadPortalExperimentMetricsPage />}
              />
              <Route
                path="/lead-portal/form-responses"
                element={<LeadPortalFormResponsesPage />}
              />
              <Route
                path="/lead-portal/images"
                element={<LeadPortalImagesPage />}
              />
              <Route
                path="/lead-portal/images/:packageId"
                element={<LeadPortalImagePackageDetailPage />}
              />
              <Route
                path="/lead-portal/simple-form-styles"
                element={<LeadPortalSimpleFormStylesPage />}
              />
              <Route
                path="/lead-portal/image-prompts"
                element={<LeadPortalImagePromptPage />}
              />
              <Route
                path="/lead-portal/email-template"
                element={<LeadPortalEmailTemplatePage />}
              />
              <Route
                path="/lead-portal/temporary-checkout"
                element={<TemporaryCheckoutPage />}
              />
              <Route path="/chat-dialogs" element={<ChatDialogListPage />} />
              <Route path="/chat-dialogs/new" element={<NewChatDialogPage />} />
              <Route path="/prompt-entities" element={<PromptEntitiesPage />} />
              <Route
                path="/prompt-domains"
                element={<PromptDomainListPage />}
              />
              <Route
                path="/prompt-domains/new"
                element={<NewPromptDomainPage />}
              />
              <Route
                path="/prompt-domains/:id/edit"
                element={<EditPromptDomainPage />}
              />
              <Route
                path="/prompt-entities/new"
                element={<NewPromptEntityPage />}
              />
              <Route
                path="/prompt-entities/:entityId"
                element={<PromptEntityDescriptionPage />}
              />
              <Route
                path="/prompt-entities/:entityId/attributes"
                element={<PromptAttributesPage />}
              />
              <Route path="/prompts" element={<PromptListPage />} />
              <Route path="/prompts/new" element={<NewPromptPage />} />
              <Route path="/prompts/:id/edit" element={<EditPromptPage />} />
              <Route
                path="/ai-prompt-schema-templates"
                element={<AiPromptSchemaTemplateListPage />}
              />
              <Route
                path="/ai-prompt-schema-templates/:templateKey/edit"
                element={<EditAiPromptSchemaTemplatePage />}
              />
              <Route
                path="/facebook-campaigns"
                element={<FacebookCampaignExperimentsPage />}
              />
              <Route
                path="/facebook-campaigns/ready"
                element={<FacebookExperimentsReadyPage />}
              />
              <Route path="/whatsapp" element={<WhatsAppConsolePage />} />
              <Route
                path="/settings/privacy-policy"
                element={<PrivacyPolicySettingsPage />}
              />
              <Route
                path="/settings/email-service"
                element={<EmailSettingsPage />}
              />
              <Route path="*" element={<HomePage />} />
            </Routes>
          </div>
        </main>
        <ToastContainer position="top-right" />
      </div>
    </div>
  );
}
