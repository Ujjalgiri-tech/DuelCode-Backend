import { Icon } from "./Icon";

export function Logo() {
  return (
    <div className="logo">
      <span>
        <Icon name="braces" />
      </span>
      <strong>
        Duel<i>Code</i>
      </strong>
    </div>
  );
}

export default Logo;
