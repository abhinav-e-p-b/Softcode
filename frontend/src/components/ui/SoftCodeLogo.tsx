export function SoftCodeLogo({ showWordmark = true }: { showWordmark?: boolean }) {
    return (
        <span className="inline-flex items-center gap-2.5">
            <svg
                width="30"
                height="30"
                viewBox="0 0 16 16"
                aria-hidden="true"
                shapeRendering="crispEdges"
                className="shrink-0 rounded-[2px] border-2 border-line bg-[#050818]"
            >
                {/* Top-left blueprint block */}
                <rect x="2" y="2" width="4" height="4" fill="#16AAFF" />
                {/* Bottom-right blueprint block */}
                <rect x="10" y="10" width="4" height="4" fill="#FACC15" />
                {/* Connector path */}
                <rect x="6" y="4" width="3" height="2" fill="#9AA6BF" />
                <rect x="7" y="6" width="2" height="4" fill="#9AA6BF" />
                <rect x="7" y="10" width="3" height="2" fill="#9AA6BF" />
                {/* Top-right node */}
                <rect x="10" y="2" width="4" height="4" fill="#84CC16" />
                {/* Bottom-left node */}
                <rect x="2" y="10" width="4" height="4" fill="#3D4D6B" />
            </svg>
            {showWordmark && (
                <span className="font-pixel text-xl font-bold tracking-wide text-fg">
                    Soft<span className="text-primary">Code</span>
                </span>
            )}
        </span>
    );
}